package com.mora.digcam;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Tahap kedua mode rekam analog: distorsi sinyal, feedback frame, OSD. */
final class Bend {
    private static final FloatBuffer QUAD = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    static { QUAD.put(new float[]{-1,-1, 1,-1, -1,1, 1,1}).position(0); }

    private static final String VS =
        "attribute vec2 p; uniform float flip; varying vec2 uv;" +
        "void main(){ uv = vec2(p.x*.5+.5, .5 - p.y*.5*flip); gl_Position = vec4(p,0.,1.); }";

    private static final String BLIT =
        "precision highp float; varying vec2 uv; uniform sampler2D tex; uniform float rot;\n" +
        "void main(){ vec2 q = uv; if(rot>.5) q = rot<1.5 ? vec2(1.-uv.y, uv.x) : vec2(uv.y, 1.-uv.x);\n" +
        "  gl_FragColor = vec4(texture2D(tex, q).rgb, 1.); }\n";

    private static final String FS =
        "precision highp float; varying vec2 uv;\n" +
        "uniform sampler2D tex, prev, stamp; uniform vec2 px; uniform float kind, amt, bw, fish, seed, time;\n" +
        "uniform vec4 dna, k1; uniform vec3 k2; uniform float pal;\n" +
        "uniform vec4 pa, pb, pc, pd; uniform float lvl, tco, edgeFix;\n" +
        "float rnd(vec2 q){ return fract(sin(dot(q, vec2(12.9898,78.233)))*43758.5453); }\n" +
        "float rnd2(vec2 q){ vec2 p = fract(q*vec2(123.34,456.21)); p += dot(p, p+45.32); return fract(p.x*p.y); }\n" +
        "vec2 mir(vec2 q){ return edgeFix>.5 ? 1.-abs(1.-mod(q,2.)) : clamp(q,0.,1.); }\n" +
        "vec3 s(vec2 q){ return texture2D(tex, mir(q)).rgb; }\n" +
        "vec3 pv(vec2 q){ return texture2D(prev, mir(q)).rgb; }\n" +
        "float Y(vec3 c){ return dot(c, vec3(.299,.587,.114)); }\n" +
        "vec3 glow(vec2 q, float r){ vec3 g = vec3(0.);\n" +
        "  for(int i=0;i<12;i++){ float a = float(i)*.5236; float k = mod(float(i),2.)<.5 ? 1. : 2.2;\n" +
        "    g += max(s(q+vec2(cos(a),sin(a))*px*r*k)-.55, 0.); }\n" +
        "  return g/12.; }\n" +
        "vec3 glow8(vec2 q, float r){ vec3 g = vec3(0.);\n" +
        "  for(int i=0;i<8;i++){ float a = float(i)*.7854; float k = mod(float(i),2.)<.5 ? 1. : 2.2;\n" +
        "    g += max(s(q+vec2(cos(a),sin(a))*px*r*k)-.55, 0.); }\n" +
        "  return g/8.; }\n" +
        "vec3 soft(vec2 q, float r){ return (s(q)*2. + s(q+vec2(px.x*r,0.)) + s(q-vec2(px.x*r,0.)) + s(q+vec2(0.,px.y*r)) + s(q-vec2(0.,px.y*r)))/6.; }\n" +
        "vec3 thermal(float l){ l = clamp(l,0.,1.)*5.;\n" +
        "  if(l<1.) return mix(vec3(0.,0.,.08), vec3(.10,.05,.85), l);\n" +
        "  if(l<2.) return mix(vec3(.10,.05,.85), vec3(.90,.05,.75), l-1.);\n" +
        "  if(l<3.) return mix(vec3(.90,.05,.75), vec3(1.,.15,.02), l-2.);\n" +
        "  if(l<4.) return mix(vec3(1.,.15,.02), vec3(1.,.92,.05), l-3.);\n" +
        "  return mix(vec3(1.,.92,.05), vec3(1.), l-4.); }\n" +
        "vec3 pick(vec3 a, vec3 b, vec3 c, vec3 d, float i){ return i<.5 ? a : i<1.5 ? b : i<2.5 ? c : d; }\n" +
        "vec3 zone(float i){ i = mod(i, 4.);\n" +
        "  if(pal<.5) return pick(vec3(.05,.72,.10), vec3(.82,.93,.28), vec3(1.,.64,.86), vec3(.96,.34,.10), i);\n" +
        "  if(pal<1.5) return pick(vec3(.50,.16,.98), vec3(.06,.02,.86), vec3(1.,.02,.62), vec3(.10,.0,.20), i);\n" +
        "  if(pal<2.5) return pick(vec3(.93,.68,.86), vec3(.80,.66,.93), vec3(.98,.83,.85), vec3(.72,.80,.93), i);\n" +
        "  return pick(vec3(.96,.14,.95), vec3(.30,.74,1.), vec3(1.,.52,.94), vec3(.62,.95,.30), i); }\n" +
        "vec3 acid(float i){ return i<.5 ? vec3(.02,.0,.08) : i<1.5 ? vec3(.45,1.,.05) : i<2.5 ? vec3(1.,.08,.62) :\n" +
        "  i<3.5 ? vec3(1.,.48,.02) : i<4.5 ? vec3(.02,.92,.95) : vec3(1.,.95,.08); }\n" +
        "float seg7(vec2 p, float n){\n" +
        "  if(p.x<0.||p.x>1.||p.y<0.||p.y>1.) return 0.;\n" +
        "  float m = n<.5?63. : n<1.5?6. : n<2.5?91. : n<3.5?79. : n<4.5?102. : n<5.5?109. : n<6.5?125. : n<7.5?7. : n<8.5?127. : 111.;\n" +
        "  float on = 0.; float w = .16;\n" +
        "  float a = step(p.y,w*.6), g = step(abs(p.y-.5),w*.3), d_ = step(1.-w*.6,p.y);\n" +
        "  float lf = step(p.x,w), rt = step(1.-w,p.x), up = step(p.y,.5), dn = 1.-up;\n" +
        "  float bit[7]; bit[0]=a; bit[1]=rt*up; bit[2]=rt*dn; bit[3]=d_; bit[4]=lf*dn; bit[5]=lf*up; bit[6]=g;\n" +
        "  for(int i=0;i<7;i++){ if(mod(floor(m/exp2(float(i))),2.)>.5) on = max(on, bit[i]); }\n" +
        "  return on; }\n" +
        "float ell(vec2 p, vec2 c, vec2 r){ return (length((p-c)/r)-1.)*min(r.x,r.y); }\n" +
        "vec3 pigeon(vec3 c, vec2 p){\n" +
        "  float body = ell(p, vec2(.34,.93), vec2(.19,.115));\n" +
        "  float neck = ell(p, vec2(.455,.845), vec2(.055,.10));\n" +
        "  float head = ell(p, vec2(.475,.755), vec2(.058,.056));\n" +
        "  float tail = max(ell(p, vec2(.14,.955), vec2(.15,.040)), p.x-.22);\n" +
        "  float beak = max(ell(p, vec2(.535,.765), vec2(.052,.018)), .515-p.x);\n" +
        "  float d_ = min(min(body,neck), min(head,tail));\n" +
        "  vec3 col = mix(vec3(.20,.21,.25), vec3(.42,.43,.48), smoothstep(.06,-.06,p.y-.90+ (p.x-.34)*.4));\n" +
        "  col = mix(col, vec3(.15,.30,.24), smoothstep(.02,-.02,neck)*.7);\n" +
        "  col += .22*smoothstep(.03,-.03,ell(p, vec2(.31,.895), vec2(.085,.035)));\n" +
        "  c = mix(c, col, smoothstep(.008,-.004,d_));\n" +
        "  c = mix(c, vec3(.55,.40,.20), smoothstep(.006,-.003,beak));\n" +
        "  c = mix(c, vec3(.95,.45,.05), smoothstep(.004,-.002,length(p-vec2(.492,.745))-.012));\n" +
        "  c = mix(c, vec3(.02), smoothstep(.003,-.002,length(p-vec2(.494,.745))-.005));\n" +
        "  return c; }\n" +
        "vec3 dv(vec2 q, float line, float t, float amt_){\n" +
        "  float odd = mod(floor(line*.5),2.);\n" +
        "  q.x = .5 + (q.x-.5)*(1.-.16*pd.x);\n" +
        "  if(pd.y>0.){ vec2 o_ = q-.5; float r2 = dot(o_*vec2(1.0,.85), o_*vec2(1.0,.85)); q = .5 + o_*mix(1., .58+1.05*r2, pd.y); }\n" +
        "  if(pd.z>0.) q = .5 + (q-.5)*.72;\n" +
        "  q.x += (odd-.5)*px.x*2.2*pb.x*(.5+abs(sin(time*2.3)));\n" +
        "  float bend_ = amt_*lvl;\n" +
        "  float blk = floor(uv.y*(10.+floor(dna.x*16.)));\n" +
        "  if(rnd2(vec2(blk, t+dna.y*91.)) < .30*pc.w*bend_) q.x += (rnd2(vec2(t,blk+7.))-.5)*.30*pc.w*bend_;\n" +
        "  float rad_ = 1.+3.2*pa.x*(.5+.5*amt_);\n" +
        "  vec3 c = soft(q, rad_);\n" +
        "  if(pb.w>0.){ vec2 bs = px*7.; vec2 mid = (floor(q/bs)+.5)*bs;\n" +
        "    vec3 b_ = soft(mid,3.); c = mix(c, b_ + (c-b_)*.45, .55*pb.w*amt_); }\n" +
        "  if(pb.z>0.){ float k = pb.z*(.4+amt_);\n" +
        "    vec3 left = (s(q-vec2(px.x*5.*k,0.)) + s(q-vec2(px.x*11.*k,0.)) + s(q-vec2(px.x*18.*k,0.)))/3.;\n" +
        "    c = vec3(Y(c)) + mix(c-Y(c), left-Y(left), clamp(.55*pb.z,0.,.9));\n" +
        "    c.r += (s(q-vec2(px.x*9.*k,0.)).r - s(q).r)*.55*min(pb.z,1.6);\n" +
        "    c.gb += (s(q+vec2(px.x*4.*k,0.)).gb - s(q).gb)*.45*min(pb.z,1.6); }\n" +
        "  c = vec3(Y(c)) + (c-Y(c))*mix(1., pa.y, .4+.6*amt_);\n" +
        "  c *= mix(vec3(1.), vec3(1.10,1.0,.86), pa.z);\n" +
        "  if(pc.x>0.){ float y = Y(c); float k_ = fract(y*(1.2+dna.z) + dna.x + floor(uv.x*2.+dna.y)*.17);\n" +
        "    vec3 fc = .5+.5*cos(6.2832*(k_ + vec3(0.,.33,.66) + dna.w));\n" +
        "    c = mix(c, fc*(.25+1.1*y), clamp(pc.x*bend_,0.,.92)); }\n" +
        "  if(pc.y>0.){ float col = floor(uv.x/(px.x*2.)); float r_ = rnd2(vec2(col, dna.z*31.));\n" +
        "    if(r_ > 1.-.45*pc.y*bend_){ vec3 up_ = s(vec2(q.x, q.y-.05-.25*rnd2(vec2(col,3.)))); c = mix(c, max(c,up_).gbr, .75); } }\n" +
        "  if(pc.z>0.){ float lv = floor(mix(28., 4., clamp(pc.z*bend_,0.,1.))); c = floor(c*lv+.5)/lv; }\n" +
        "  c += glow8(q,6.)*pb.y*(.4+amt_);\n" +
        "  vec3 over = max(c-.82, 0.); c = min(c,.82) + .18*(1.-exp(-over*5.));\n" +
        "  if(pd.z>0.) c = pigeon(c, uv);\n" +
        "  vec2 g2 = floor(uv/(px*1.4)) + fract(time*7.7)*61.;\n" +
        "  float dk = 1.-clamp(Y(c),0.,1.);\n" +
        "  c += (rnd2(g2)-.5)*pa.w*(.05+.10*dk)*(.3+amt_);\n" +
        "  c += (vec3(rnd2(g2+3.), rnd2(g2+9.), rnd2(g2+21.))-.5)*pa.w*.05*dk;\n" +
        "  if(pd.w>0.){ float row_ = floor(uv.y*90.); float hit = step(1.-.07*pd.w*amt_, rnd2(vec2(row_, t)));\n" +
        "    c += hit*(rnd2(vec2(floor(uv.x*60.), row_+t))-.25)*.8;\n" +
        "    float bar_ = 1.-smoothstep(0.,.09, abs(uv.y-fract(time*.17+seed*.1)));\n" +
        "    c = mix(c, vec3(Y(c)*.8+rnd2(g2+5.)*.35), bar_*.7*pd.w*amt_);\n" +
        "    c *= vec3(.94,1.02,.93); }\n" +
        "  if(pb.x>0.) c = mix(c, pv(uv), .22*pb.x*odd*amt_);\n" +
        "  c *= 1. - (.03+.05*pb.x)*odd;\n" +
        "  if(pd.y>0.){ vec2 o_ = (uv-.5)*vec2(1.,1.12); c *= 1. - smoothstep(.40,.56,length(o_))*pd.y; }\n" +
        "  if(pd.z>0.) c *= 1. - .45*smoothstep(.12,.5,dot(uv-.5,uv-.5));\n" +
        "  return c; }\n" +
        "vec3 ramp(float h){ h = fract(h)*5.;\n" +
        "  if(h<1.) return vec3(0.,.92,.95);\n" +
        "  if(h<2.) return vec3(.06,.16,.92);\n" +
        "  if(h<3.) return vec3(.05,.85,.18);\n" +
        "  if(h<4.) return vec3(1.,.94,.05);\n" +
        "  return vec3(.95,.07,.05); }\n" +
        "float vn(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.-2.*f);\n" +
        "  return mix(mix(rnd(i), rnd(i+vec2(1.,0.)), f.x), mix(rnd(i+vec2(0.,1.)), rnd(i+vec2(1.,1.)), f.x), f.y); }\n" +
        "vec3 rig(vec2 q, float t, float amt_){\n" +
        "  float m0 = clamp(amt_*1.35, 0., 1.), m = clamp(amt_*1.35*lvl, 0., 1.);\n" +
        "  float s1 = pa.x, g = pa.y, s2 = pa.z, w = pa.w, dk = pb.x, me = pb.y*m, k = pb.z*me, s3 = pb.w;\n" +
        "  float d1 = pc.x, d2 = pc.y, d3 = pc.z, d4 = pc.w, d5 = pd.x, d6 = pd.y, d7 = pd.z, d8 = pd.w, d9 = k2.x, d10 = k2.y;\n" +
        "  vec2 grid = floor(uv/(px*2.));\n" +
        "  if(s1>0.){ float row = floor(uv.y*mix(16.,72.,g)); q.x += (step(.62, rnd(vec2(row, floor(t*.5))))-.3)*.022*(.3+g)*m; }\n" +
        "  if(me>0.){ float y0 = Y(s(q));\n" +
        "    q.x += (sin(q.y*23. + y0*9.)*.05 + (Y(s(q+vec2(0.,.025)))-.5)*.11)*k;\n" +
        "    q.y -= (y0*.17 - .05 + sin(q.x*31.)*.022)*k; }\n" +
        "  if(d8>0.){ float col = floor(uv.x/(px.x*3.)); float r_ = rnd(vec2(col, 5.));\n" +
        "    float lift = max(r_-.3, 0.)*.34*m; q.y -= lift*smoothstep(.15,.65, Y(s(q-vec2(0.,lift)))); }\n" +
        "  if(d9>0. && uv.x>.5){ q.x += .06*m; q.y += .018*m; }\n" +
        "  float dx = (s1*(.004+.024*g) + d2*.016)*m;\n" +
        "  vec3 c = vec3(s(q+vec2(dx,0.)).r, s(q).g, s(q-vec2(dx,0.)).b);\n" +
        "  if(me>0.){ vec3 sm = (s(q+vec2(0.,-.04*k)) + s(q+vec2(.03*k,.008)) + s(q-vec2(.03*k,-.02*k)))/3.; c = mix(c, sm, .65*me); }\n" +
        "  if(s1>0.){ float lines = step(.5, fract(uv.y*mix(50.,200.,g)));\n" +
        "    float zone_ = step(.45, rnd(vec2(floor(uv.y*mix(8.,34.,g)), floor(t*.25))));\n" +
        "    float h = fract(Y(c)*1.6 + floor(uv.y*14.)*.19);\n" +
        "    vec3 fc = h<.34 ? vec3(0.,.92,.95) : h<.67 ? vec3(1.,.08,.80) : vec3(.15,.95,.25);\n" +
        "    c = mix(c, fc*(.22+1.05*Y(c)), clamp((.30+.55*g)*(.55+.45*zone_), 0., .9)*m);\n" +
        "    c *= 1. - .30*lines*(.3+g)*m; }\n" +
        "  if(s2>0.){ float n_ = floor(mix(4.,10.,w)+.5); float l = floor(clamp(Y(c),0.,.999)*n_)/(n_-1.);\n" +
        "    c = mix(c, ramp(l*.8 + w*.9 + .16), .93*m); }\n" +
        "  if(s3>0.){ vec3 sol = mix(c*1.7, (1.-c)*1.7, step(.5, c)); c = mix(c, sol, .9*m); }\n" +
        "  if(dk>0.){ float y0 = Y(c); vec3 dim = c*vec3(.04,.06,.24) + vec3(.004,.006,.05);\n" +
        "    dim.r += smoothstep(.55,.95,y0)*.55;\n" +
        "    dim += step(.988, rnd(grid + t))*vec3(.55,.20,.35);\n" +
        "    c = mix(c, dim, clamp(m0*1.5,0.,1.)); }\n" +
        "  if(me>0.){ vec3 ir = .5+.5*cos(6.2832*(Y(c)*1.7 + q.x*.8 + q.y*.5 + vec3(.62,.30,0.)));\n" +
        "    c = mix(c, ir*(.18+1.05*Y(c)), .82*k);\n" +
        "    c += step(1.-.02*k, rnd(grid + fract(time*3.)*53.))*.9; }\n" +
        "  if(d1>0.){ float h = fract(Y(c)*1.7 + .1);\n" +
        "    vec3 fc = h<.34 ? vec3(1.,.02,.85) : h<.67 ? vec3(0.,.95,1.) : vec3(.72,1.,.02);\n" +
        "    c = mix(c, fc*(.28+.95*Y(c)), .82*m); }\n" +
        "  if(d2>0.) c = mix(c, vec3((c.g+c.b)*.5, c.r*.9+.05, c.r), .75*m);\n" +
        "  if(d3>0.) c = mix(c, 1.-c, step(.56, vn(uv*vec2(7.,9.) + floor(t*.2)))*m);\n" +
        "  if(d4>0.){ float lv = floor(mix(10.,3.,m)+.5); c = mix(c, floor(c*lv+.5)/lv, min(1.,m*4.)); }\n" +
        "  if(d5>0.){ float dens = max(smoothstep(.55,.12,Y(c)), smoothstep(.45,.15,uv.y));\n" +
        "    vec3 nz = vec3(rnd(grid+t), rnd(grid+t+17.), rnd(grid+t+41.));\n" +
        "    c = mix(c, step(.5,nz), step(.45, rnd(grid+t+7.))*dens*.80*m); }\n" +
        "  if(d6>0.) c *= 1. - .45*m*step(.5, fract(uv.x/(px.x*3.)));\n" +
        "  if(d7>0.){ float r_ = rnd(vec2(floor(uv.y*22.), floor(t*.34)));\n" +
        "    if(r_>.70) c = mix(c, (r_>.85 ? vec3(0.,.9,1.) : vec3(1.,.05,.75))*(.3+Y(c)), .8*m);\n" +
        "    else if(r_<.16) c *= 1.-.95*m; }\n" +
        "  if(d9>0.){ if(uv.x>.5) c *= mix(vec3(1.), vec3(.88,.46,.52), m);\n" +
        "    c += vec3(.8,.2,.2)*m*(1.-smoothstep(0., px.x*2., abs(uv.x-.5))); }\n" +
        "  if(d10>0.){ float e_ = abs(Y(s(q+px*2.5))-Y(s(q-px*2.5)));\n" +
        "    if(e_>.05 && rnd(grid+t)>.38) c = mix(c, vec3(rnd(grid+3.), rnd(grid+9.), rnd(grid+21.)), m);\n" +
        "    c = mix(c, smoothstep(.24,.74,c), m); }\n" +
        "  return c; }\n" +
        "void main(){\n" +
        "  float asp = px.y/px.x;\n" +
        "  vec2 o = uv-.5; vec2 q = uv; float out_ = 0.;\n" +
        "  if(fish>.5){ vec2 a = o*vec2(asp,1.); float r2 = dot(a,a);\n" +
        "    q = .5 + o*(.62 + .95*r2);\n" +
        "    out_ = max(step(.5, max(abs(q.x-.5), abs(q.y-.5))), smoothstep(.66,.70, sqrt(r2))); }\n" +
        "  float t = floor(time*12.) + seed;\n" +
        "  float line = floor(uv.y/px.y);\n" +
        "  float band = 0.;\n" +
        "  if(kind>2.5 && kind<4.5){\n" +
        // sobekan horizontal acak dan batang bergulir
        "    float blk = floor(uv.y*(9.+mod(seed,7.)));\n" +
        "    if(rnd(vec2(blk,t)) < .08+.30*amt) q.x += (rnd(vec2(t,blk))-.5)*.30*amt;\n" +
        "    q.x += (rnd(vec2(line,t))-.5)*.012*amt;\n" +
        "    band = 1.-smoothstep(.0,.10, abs(uv.y-fract(time*.23+seed*.137)));\n" +
        "    q.x += band*.05*amt*sin(uv.y*120.+time*9.); }\n" +
        "  else if(kind<16.5) q.x += (rnd2(vec2(line,t))-.5)*px.x*(kind<2.5 ? 1.2 : .7)*amt*2.;\n" +
        "  if(kind>8.5 && kind<14.5){\n" +   // gangguan yang bisa disetel
        "    float blk = floor(uv.y*(6.+floor(dna.x*18.)));\n" +
        "    if(rnd(vec2(blk, t+dna.y*91.)) < .10*k2.z*(.5+amt)) q.x += (rnd(vec2(t,blk+7.))-.5)*.45*amt*k2.z;\n" +
        "    q.x += sin(q.y*(6.+dna.y*40.) + time*(1.+dna.z*5.))*.022*amt*k1.z;\n" +
        "    q.y += sin(q.x*(4.+dna.w*20.) - time*2.)*.010*amt*k1.z;\n" +
        "    if(kind>9.5 && kind<10.5){\n" +
        "      q.x += (q.y-.5)*(dna.x-.5)*.6*amt + step(.78, fract(q.y*(2.+floor(dna.y*5.))-time*.7))*.10*amt;\n" +
        "      q.y = fract(q.y + time*(.10+.35*dna.z)*amt*step(.45, fract(time*.31+dna.w))); }\n" +
        "    else if(kind>11.5 && kind<12.5){\n" +
        "      vec2 bs = vec2(14.+floor(dna.x*40.), 10.+floor(dna.y*30.)); vec2 id = floor(q*bs);\n" +
        "      if(rnd(id + floor(time*6.)+dna.z*50.) < .22*amt) q += (vec2(rnd(id+1.), rnd(id+2.))-.5)*.28; }\n" +
        "    else if(kind>13.5){\n" +
        "      float rows = 14.+floor(dna.y*50.);\n" +
        "      if(rnd(vec2(floor(q.y*9.), floor(time*4.)+dna.x*9.)) < .25+.5*amt) q.y = floor(q.y*rows)/rows;\n" +
        "      float e = .25+.6*dna.z;\n" +
        "      if(q.x>e && rnd(vec2(floor(uv.y*rows), floor(time*3.)+seed)) < .5*amt) q.x = mix(q.x, e, .85); } }\n" +
        "  vec3 c = s(q);\n" +
        "  float n = rnd2(floor(uv/px) + fract(time*7.31+seed)*97.) - .5;\n" +
        "  if(kind<1.5){\n" +   // CCTV clean
        "    c = mix(c, soft(q,1.6), .5);\n" +
        "    c = c*.88 + .085;\n" +
        "    c += smoothstep(.62,.95,Y(c))*(.12+.20*amt);\n" +
        "    c += glow8(q,5.)*(.5+amt);\n" +
        "    c += n*(.05+.07*amt);\n" +
        "    c *= 1. - .10*step(.5, fract(line*.5));\n" +
        "    c *= 1. - .55*smoothstep(.12,.55,dot(o,o)); }\n" +
        "  else if(kind<2.5){\n" +   // fisheye berkabut
        "    c = mix(c, soft(q,3.), .4+.4*amt);\n" +
        "    vec3 g = glow8(q,9.);\n" +
        "    c += g*(.6+1.3*amt);\n" +
        "    c = c*(.82-.08*amt) + .05+.08*amt;\n" +
        "    c += n*.11;\n" +
        "    c *= 1. - .08*step(.5, fract(line*.5));\n" +
        "    c *= 1. - .50*smoothstep(.08,.45,dot(o,o)); }\n" +
        "  else if(kind<3.5){\n" +   // circuit bent
        "    float d = .006+.030*amt;\n" +
        "    c.r = s(q+vec2(d,0.)).r; c.b = s(q-vec2(d,0.)).b;\n" +
        "    vec3 sm = (s(q-vec2(.02,0.))+s(q-vec2(.045,0.))+s(q-vec2(.08,0.)))/3.;\n" +
        "    c = vec3(Y(c)) + mix(c-Y(c), sm-Y(sm), .7)*(1.6+2.*amt);\n" +
        "    float l = clamp(Y(c),0.,1.);\n" +
        "    float k = fract(l*(1.2+1.8*amt) + time*.05 + seed*.01);\n" +
        "    vec3 pal = k<.33 ? mix(vec3(1.,.05,.85), vec3(.05,1.,.25), k*3.) : k<.66 ? mix(vec3(.05,1.,.25), vec3(1.,.95,.05), (k-.33)*3.) : mix(vec3(1.,.95,.05), vec3(1.,.05,.85), (k-.66)*3.);\n" +
        "    c = mix(c, pal*(.25+l), .35+.55*amt);\n" +
        "    vec3 sol = abs(sin(c*3.14159*(1.+amt)));\n" +
        "    c = mix(c, sol, .55*amt);\n" +
        "    c = floor(c*(9.-4.*amt)+.5)/(9.-4.*amt);\n" +
        "    c += band*vec3(.18,.05,.22) + n*.12;\n" +
        "    c *= 1. - .12*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<4.5){\n" +   // sync loss / meleleh
        "    float col = floor(uv.x*(70.+mod(seed,40.)));\n" +
        "    float wet = rnd(vec2(col, floor(time*.7)+seed));\n" +
        "    vec2 pq = uv - vec2((rnd(vec2(line*.1,t))-.5)*.006, (.004+.030*wet*wet)*(.4+amt));\n" +
        "    vec3 old = pv(pq);\n" +
        "    c.r = s(q+vec2(.012+.02*amt,0.)).r; c.b = s(q-vec2(.012+.02*amt,0.)).b;\n" +
        "    float ch = Y(s(q-vec2(.035,0.))) - Y(s(q+vec2(.035,0.)));\n" +
        "    c += vec3(ch, ch*.8, -ch)*(.8+amt);\n" +
        "    c += smoothstep(.55,.9,Y(c))*.35;\n" +
        "    float keep = (.45+.42*amt)*(.55+.45*step(.35, wet));\n" +
        "    c = mix(c, max(old*.99, c*.35), keep);\n" +
        "    float st = step(.93-.08*amt, rnd(vec2(floor(uv.y*90.), t)));\n" +
        "    c += n*(.14+.55*st*amt);\n" +
        "    c += band*.25; }\n" +
        "  else if(kind<5.5){\n" +   // SR11
        "    vec3 b = soft(q,1.8); c = mix(c, b, .7);\n" +
        "    vec3 sm = (s(q+vec2(px.x*3.,0.))+s(q+vec2(px.x*6.,0.)))*.5;\n" +
        "    c = vec3(Y(c)) + mix(c-Y(c), sm-Y(sm), .35+.5*amt);\n" +
        "    c = c*.90 + .055;\n" +
        "    c += smoothstep(.66,.96,Y(c))*(.10+.22*amt) + glow8(q,4.)*.5;\n" +
        "    c += n*(.04+.05*amt);\n" +
        "    c *= 1. - .045*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<6.5){\n" +   // night vision infra merah
        "    float y = mix(c.g, soft(q,2.2).g, .65);\n" +
        "    y = pow(max(y,0.),1.55)*.86 + glow8(q,6.).g*(.45+.8*amt);\n" +
        "    y *= 1.18 - .95*smoothstep(.03,.42,dot(o,o));\n" +
        "    y += n*(.14+.22*amt);\n" +
        "    c = vec3(.10,.98,.20)*y + vec3(.90,.10,.85)*smoothstep(.80,1.20,y);\n" +
        "    c *= 1. - .08*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<7.5){\n" +   // SX43 CCD
        "    c = mix(c, soft(q,2.), .65);\n" +
        "    vec3 v = vec3(0.), h = vec3(0.);\n" +
        "    for(int i=1;i<14;i++){ float f = float(i), w = 1.-f/14.;\n" +
        "      v += (max(s(q+vec2(0.,px.y*f*7.))-.87,0.) + max(s(q-vec2(0.,px.y*f*7.))-.87,0.))*w;\n" +
        "      h += (max(s(q+vec2(px.x*f*4.,0.))-.87,0.) + max(s(q-vec2(px.x*f*4.,0.))-.87,0.))*w; }\n" +
        "    c += v*(.55+.80*amt)*vec3(.85,.9,1.) + h*(.30+.45*amt)*vec3(1.,.9,.75);\n" +
        "    c += smoothstep(.70,.98,Y(c))*.10;\n" +
        "    c = c*vec3(1.03,1.0,.96)*.94 + .03;\n" +
        "    c += n*(.05+.05*amt);\n" +
        "    vec3 old = texture2D(prev, uv).rgb;\n" +
        "    c = mix(c, old, .30+.45*amt); }\n" +
        "  else if(kind<8.5){\n" +   // VX1000 MiniDV 3CCD
        "    c = mix(c, soft(q,1.2), .30);\n" +
        "    float l = Y(c); c = l + (c-l)*(1.+.50*amt);\n" +
        "    c = (c-.5)*(1.+.30*amt)+.5 - .02*amt;\n" +
        "    c += smoothstep(.68,.95,Y(c))*(.06+.26*amt);\n" +
        "    float v = 0.; for(int i=1;i<9;i++){ float f = float(i);\n" +
        "      v += max(Y(s(q+vec2(0.,px.y*f*9.)))-.90,0.) + max(Y(s(q-vec2(0.,px.y*f*9.)))-.90,0.); }\n" +
        "    c += v*.22*amt;\n" +
        "    c += n*(.02+.16*(1.-clamp(Y(c),0.,1.)))*(.3+amt);\n" +
        "    c *= 1. - .05*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<14.5){\n" +   // TRV tapeless dan circuit 1-5
        "    float d = (.004+.030*amt)*k1.y; float an = (dna.w-.5)*1.2;\n" +
        "    vec2 dir = vec2(cos(an), sin(an)*.5)*d;\n" +
        "    c.r = s(q+dir).r; c.b = s(q-dir).b;\n" +
        "    vec3 sm = (s(q-vec2(.025,0.))+s(q-vec2(.055,0.))+s(q-vec2(.095,0.)))/3.;\n" +
        "    c = vec3(Y(c)) + mix(c-Y(c), sm-Y(sm), clamp(.45*k2.y,0.,1.))*(1.+amt*k2.y);\n" +
        "    float w = clamp(.6*k1.x,0.,1.);\n" +
        "    if(kind<9.5){\n" +
        "      float l = Y(c)*(1.+.3*amt) + (dna.x-.5)*.35 + sin(time*.8+dna.y*6.)*.06;\n" +
        "      c = mix(c, thermal(l), clamp(.8*k1.x,0.,1.)); }\n" +
        "    else if(kind<10.5){\n" +
        "      vec3 r = dna.y<.5 ? c.gbr : c.brg; c = mix(c, r*(1.+.3*amt), w); }\n" +
        "    else if(kind<11.5){\n" +
        "      vec3 sol = abs(sin(c*3.14159*(1.+2.*amt) + dna.yzw*3.));\n" +
        "      c = mix(c, sol, clamp(.75*k1.x,0.,1.));\n" +
        "      float inv = step(.5, fract(uv.y*(1.+floor(dna.x*6.)) - time*.2));\n" +
        "      c = mix(c, 1.-c, inv*w); }\n" +
        "    else if(kind<12.5){\n" +
        "      c = mix(c, fract(c*(1.6+floor(dna.x*3.)*amt) + dna.yzw*amt*.6), w); }\n" +
        "    else if(kind<13.5){\n" +
        "      vec2 r = (uv-.5)*(.93+dna.x*.06); float a = (dna.y-.5)*.14*amt;\n" +
        "      r = mat2(cos(a), -sin(a), sin(a), cos(a))*r;\n" +
        "      vec3 old = pv(r+.5+vec2(dna.z-.5,0.)*.02);\n" +
        "      old = mix(old, old.brg, clamp(.14*k1.x,0.,1.));\n" +
        "      c = mix(c, max(c*.55, old*.985), .45+.40*amt); }\n" +
        "    else {\n" +
        "      vec3 hue = .5+.5*sin(uv.y*(5.+dna.x*20.) + time + vec3(0.,2.1,4.2) + dna.w*6.);\n" +
        "      c = mix(c, c*(.4+1.4*hue), w); }\n" +
        "    if(k2.x>0.01){ float lv = floor(mix(24., 3., clamp(amt*k2.x*.8,0.,1.))); c = floor(c*lv+.5)/lv; }\n" +
        "    c += n*.20*amt*k1.w;\n" +
        "    c += step(.985-.06*amt*k1.w, rnd(vec2(floor(uv.y*130.), t+dna.z*31.)))*n*k1.w;\n" +
        "    c *= 1. - .10*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<15.5){\n" +   // datamosh
        "    vec2 bs = vec2(40.,30.); vec2 id = floor(uv*bs), mid = (id+.5)/bs;\n" +
        "    float beat = floor(time*.45 + seed);\n" +
        "    float gx = Y(s(mid+vec2(.03,0.))) - Y(s(mid-vec2(.03,0.)));\n" +
        "    float gy = Y(s(mid+vec2(0.,.03))) - Y(s(mid-vec2(0.,.03)));\n" +
        "    vec2 mv = vec2(gx,gy)*.05 + (vec2(rnd(id+beat), rnd(id+beat+7.))-.5)*.008\n" +
        "      + (vec2(rnd(vec2(beat,1.)), rnd(vec2(beat,2.)))-.5)*.022;\n" +
        "    vec3 old = pv(uv - mv*(.4+1.4*amt));\n" +
        "    float fresh_ = step(fract(time*.45+seed), .07);\n" +
        "    float stick = step(rnd(id*1.7+beat), .35+.6*amt);\n" +
        "    c = mix(c, old + (c - s(q - mv*2.))*.25, stick*(1.-fresh_));\n" +
        "    c += n*.03; }\n" +
        "  else if(kind<16.5){\n" +   // CCTV tabung: bloom dan burn-in
        "    c = mix(c, soft(q,2.), .55);\n" +
        "    float y = Y(c); c = mix(vec3(y), c, .45)*vec3(.96,1.02,.98);\n" +
        "    c += glow8(q,8.)*(.6+1.2*amt);\n" +
        "    vec3 old = texture2D(prev, uv).rgb;\n" +
        "    float burn = smoothstep(.70,.95,Y(old));\n" +
        "    c = max(c, old*(.90+.085*amt)*burn);\n" +
        "    c += n*.08;\n" +
        "    c *= 1. - .12*step(.5, fract(line*.5));\n" +
        "    c *= 1. - .60*smoothstep(.10,.48,dot(o,o)); }\n" +
        "  else if(kind<17.5){\n" +   // Circuit Bend A400: geometri utuh, latar gradasi, subjek siluet
        "    float y0 = Y(soft(q,1.2));\n" +
        "    float wide = (Y(s(q+vec2(px.x*9.,0.)))+Y(s(q-vec2(px.x*9.,0.)))+Y(s(q+vec2(0.,px.y*9.)))+Y(s(q-vec2(0.,px.y*9.)))+y0*2.)/6.;\n" +
        "    float mean_ = 0.; for(int i=0;i<3;i++) for(int j=0;j<3;j++) mean_ += Y(s(vec2(.17+.33*float(i), .17+.33*float(j))));\n" +
        "    float thr = clamp(mean_/9.*.70 + (dna.y-.5)*.06 + (amt-.5)*.08, .13, .46);\n" +
        "    float col = floor(uv.x/px.x);\n" +
        "    float cr = rnd(vec2(col, dna.z*31.+1.)), cr2 = rnd(vec2(floor(col/3.), dna.w*17.+5.));\n" +
        "    float sub = 1.-smoothstep(thr-.012, thr+.012, y0);\n" +
        "    float tn = clamp((wide-thr)/(1.-thr), 0., 1.);\n" +
        "    float k = tn*(1.6+1.6*amt) + uv.x*(.8+1.6*dna.z) + uv.y*.35 + dna.w*4. + (cr2-.5)*.35;\n" +
        "    k += step(fract((uv.y+uv.x*(dna.x-.5)*.5)*1.6+dna.y), .20);\n" +
        "    float f = smoothstep(.30,.70, fract(k));\n" +
        "    vec3 bg = mix(zone(floor(k)), zone(floor(k)+1.), f);\n" +
        "    bg *= .78 + .34*smoothstep(.0,.55,tn);\n" +
        "    bg = mix(bg, vec3(1.,.95,.92), smoothstep(.90,1.0,y0)*.6);\n" +
        "    bg *= 1. + (cr-.5)*.22;\n" +
        "    float det = clamp(y0/thr, 0., 1.);\n" +
        "    float seg = rnd(vec2(col, floor(uv.y*(5.+cr*22.) + cr*9.)));\n" +
        "    float sty;\n" +
        "    if(pal<.5) sty = dna.x<.5 ? 0. : 2.;\n" +
        "    else if(pal<1.5) sty = dna.x<.5 ? 4. : 2.;\n" +
        "    else if(pal<2.5) sty = dna.x<.6 ? 3. : 0.;\n" +
        "    else sty = dna.x<.7 ? 1. : 0.;\n" +
        "    vec3 fg = vec3(.035,.02,.03);\n" +
        "    fg += vec3(.11,.05,.09)*step(.72,cr)*(.3+.7*seg);\n" +
        "    if(sty>.5 && sty<1.5){\n" +
        "      vec3 hue = cr<.55 ? vec3(.12,.10,.72) : cr<.72 ? vec3(.55,.05,.28) : cr<.86 ? vec3(.05,.45,.22) : vec3(.55,.22,.75);\n" +
        "      fg = vec3(.07,.04,.14) + hue*step(.30,cr2)*step(.35,seg)*(.35+.65*det); }\n" +
        "    else if(sty>1.5 && sty<2.5){\n" +
        "      float lit = smoothstep(.55,.80, det + (seg-.5)*.18);\n" +
        "      fg = mix(fg, mix(vec3(.10,.75,.15), vec3(1.,.90,.05), smoothstep(.75,.95,det)), lit); }\n" +
        "    else if(sty>2.5 && sty<3.5){\n" +
        "      float r3 = rnd(floor(uv/(px*2.)) + 3.);\n" +
        "      fg = vec3(.20,.04,.13) + vec3(-.10,.34,.06)*step(.55,det+(r3-.5)*.7) + vec3(.45,.40,.55)*smoothstep(.80,1.,det)*step(.6,r3); }\n" +
        "    else if(sty>3.5) fg = vec3(.94,.76,.82)*(.90+.16*det);\n" +
        "    c = mix(bg, fg, sub);\n" +
        "    float l_ = Y(s(q-vec2(px.x*3.,0.))), r_ = Y(s(q+vec2(px.x*3.,0.)));\n" +
        "    float u_ = Y(s(q-vec2(0.,px.y*3.))), d_ = Y(s(q+vec2(0.,px.y*3.)));\n" +
        "    float hi4 = max(max(l_,r_), max(u_,d_)), lo4 = min(min(l_,r_), min(u_,d_));\n" +
        "    float rim = step(thr,hi4)*step(lo4,thr)*step(.12,hi4-lo4);\n" +
        "    vec3 rc = l_>r_ ? vec3(1.,.55,.85) : vec3(.82,1.,.22);\n" +
        "    if(pal>.5 && pal<1.5) rc = l_>r_ ? vec3(.92,.90,1.) : vec3(.20,.10,1.);\n" +
        "    c = mix(c, rc, rim*(.65+.35*sub));\n" +
        "    float drag = step(.93, cr2)*(1.-sub);\n" +
        "    c = mix(c, s(vec2(q.x, max(0., q.y-.06-.10*cr))).gbr, drag*.45*amt);\n" +
        "    if(dna.w>.72) c *= 1. - .30*step(.5, fract(line*.5));\n" +
        "    vec2 g2 = floor(uv/(px*1.15)) + fract(time*5.3)*71.;\n" +
        "    vec3 nz = vec3(rnd(g2+1.3), rnd(g2+7.7), rnd(g2+19.1))-.5;\n" +
        "    c += nz * mix(.26+.20*amt, sty>3.5 ? .24 : .10, sub);\n" +
        "    vec2 by_ = mod(floor(uv/px), 2.);\n" +
        "    c *= 1. + .09*(by_.x-.5) - .07*(by_.y-.5); }\n" +
        "  else if(kind<18.5){\n" +   // Hi8 CCD-TRV78E
        "    float hunt = smoothstep(.80,1., sin(time*.83+seed)*sin(time*.31+1.7));\n" +
        "    vec2 shake = vec2(sin(time*2.1)+.5*sin(time*3.7+1.), sin(time*1.7+2.)+.5*cos(time*4.3))*.0022*amt;\n" +
        "    vec2 hq = .5 + (q-.5)*(.988 - .007*sin(time*.47) - .006*hunt*amt) + shake;\n" +
        "    float odd = mod(floor(line*.5), 2.);\n" +
        "    hq.x += (odd-.5)*px.x*1.6*amt*(1.+abs(cos(time*2.1)));\n" +
        "    float rad_ = 1.7 + 3.5*hunt*amt;\n" +
        "    c = soft(hq, rad_); c = mix(c, soft(hq+vec2(px.x*2.,0.), rad_), .4);\n" +
        "    vec3 sm = (s(hq-vec2(px.x*4.,0.)) + s(hq-vec2(px.x*9.,0.)) + s(hq-vec2(px.x*14.,px.y)))/3.;\n" +
        "    c = vec3(Y(c)) + mix(c-Y(c), sm-Y(sm), .5+.35*amt)*(1.+.25*amt);\n" +
        "    float scene = (Y(s(vec2(.25,.25)))+Y(s(vec2(.75,.25)))+Y(s(vec2(.5,.5)))+Y(s(vec2(.25,.75)))+Y(s(vec2(.75,.75))))*.2;\n" +
        "    float night = 1.-smoothstep(.18,.55,scene);\n" +
        "    c *= 1. + .07*amt*sin(time*.6)*sin(time*.23+2.) + .10*hunt*amt;\n" +
        "    c = (c - .055*amt)*(1.+.14*amt);\n" +
        "    c = max(c, 0.);\n" +
        "    vec3 cast_ = mix(vec3(.96,.95,1.10), vec3(.98,.82,1.34), night);\n" +
        "    c *= mix(vec3(1.), cast_, .35+.65*amt);\n" +
        "    c += vec3(.035,.0,.075)*night*amt*smoothstep(.03,.35,Y(c))*(1.-smoothstep(.5,.9,Y(c)));\n" +
        "    c += glow(hq,8.)*(.7+1.1*amt)*vec3(.95,.90,1.10);\n" +
        "    c += smoothstep(.70,.95,Y(c))*(.10+.25*amt);\n" +
        "    vec2 g2 = floor(uv/(px*2.)) + fract(time*9.7)*83.;\n" +
        "    float dk = 1.-clamp(Y(c)*1.6,0.,1.);\n" +
        "    c += (vec3(rnd(g2+2.1), rnd(g2+5.3), rnd(g2+9.9))-.5)*(.04+.20*dk*(.5+.5*night))*(.4+amt);\n" +
        "    vec3 old = texture2D(prev, uv).rgb;\n" +
        "    c = mix(c, old, (.16+.30*amt)*(.6+.4*odd));\n" +
        "    c = floor(c*48.+.5)/48.;\n" +
        "    c *= 1. - .06*amt*odd; }\n" +
        "  else if(kind<19.5){\n" +   // PRISM: bola fisheye + false color
        "    vec2 a = o*vec2(asp,1.); float r = length(a)/.49;\n" +
        "    vec2 bq = .5 + o*(.40 + .85*r*r*r);\n" +
        "    float y = Y(soft(bq,1.6));\n" +
        "    float sob = abs(Y(s(bq+vec2(px.x*2.5,0.)))-Y(s(bq-vec2(px.x*2.5,0.)))) + abs(Y(s(bq+vec2(0.,px.y*2.5)))-Y(s(bq-vec2(0.,px.y*2.5))));\n" +
        "    vec2 low = floor(uv/(px*2.)) + fract(time*6.1)*59.;\n" +
        "    float v = clamp((y-.5)*(1.15+.6*amt)+.5 + (rnd(low)-.5)*.10, 0., .999);\n" +
        "    float z = floor(v*(5.+floor(dna.y*3.)));\n" +
        "    float idx = v<.13 ? 0. : 1. + mod(z + floor(dna.x*5.), 5.);\n" +
        "    c = mix(vec3(y), acid(idx), .60+.40*amt);\n" +
        "    float h = y*9. + sob*5. + dna.z*6. + time*.6;\n" +
        "    vec3 rainbow = .5+.5*cos(6.2832*(h*.33 + vec3(0.,.33,.66)));\n" +
        "    c = mix(c, rainbow*1.25, smoothstep(.10,.30,sob)*(.5+.5*amt));\n" +
        "    c += (vec3(rnd(low+3.), rnd(low+11.), rnd(low+27.))-.5)*(.10+.12*amt);\n" +
        "    c *= 1. - .10*step(.5, fract(line*.5));\n" +
        "    c *= 1. - smoothstep(.82,1.0,r); }\n" +
        "  else if(kind<20.5){\n" +   // Solarised Contour
        "    vec2 tq = q;\n" +
        "    float blk = floor(uv.y*(24.+floor(dna.x*30.)));\n" +
        "    if(rnd(vec2(blk, t+dna.y*51.)) < .04+.14*amt) tq.x += (rnd(vec2(t,blk+3.))-.5)*.16*amt;\n" +
        "    float y = Y(soft(tq,1.4));\n" +
        "    float thr = .30 + .10*dna.y;\n" +
        "    float sol = abs(sin(y*3.14159*(1.6+amt+dna.z)));\n" +
        "    float lv = floor(clamp(sol,0.,.999)*3.);\n" +
        "    c = lv<.5 ? vec3(.06,.07,.01) : lv<1.5 ? vec3(.30,.33,.04) : vec3(.55,.56,.08);\n" +
        "    float band_ = fract(uv.y*(1.6+dna.w*3.) + dna.x + time*.07);\n" +
        "    if(band_<.13) c = mix(c, vec3(.95,.04,.72)*(.45+sol), .75);\n" +
        "    else if(band_>.52 && band_<.62) c = mix(c, vec3(.55,1.,.05)*(.45+sol), .75);\n" +
        "    float sub = 1.-smoothstep(thr-.03, thr+.03, y);\n" +
        "    c = mix(c, vec3(.015,.01,.0), sub);\n" +
        "    float near_ = 0.; float field = 0.;\n" +
        "    for(int i=0;i<10;i++){ float an = float(i)*.6283; vec2 dv = vec2(cos(an),sin(an))*px;\n" +
        "      near_ = max(near_, smoothstep(thr, thr+.10, Y(s(tq+dv*8.))));\n" +
        "      field += step(.80, Y(s(tq+dv*14.))) + step(.80, Y(s(tq+dv*30.))) + step(.80, Y(s(tq+dv*50.))); }\n" +
        "    c = mix(c, vec3(.96,.05,.02), sub*near_*(.6+.4*amt));\n" +
        "    float hl = step(.80,y); field = field/30.;\n" +
        "    float ring = floor(field*11.);\n" +
        "    if(field>.04 && hl<.5){\n" +
        "      float m = mod(ring + floor(dna.z*4.), 4.);\n" +
        "      vec3 rc = m<.5 ? vec3(.0,.95,1.) : m<1.5 ? vec3(.05,.15,.95) : m<2.5 ? vec3(1.,.50,.0) : vec3(.95,.05,.03);\n" +
        "      c = mix(c, rc, .55+.40*amt); }\n" +
        "    c = mix(c, vec3(1.,.99,.86), hl);\n" +
        "    float gx = Y(s(tq+vec2(px.x*2.,0.))) - Y(s(tq-vec2(px.x*2.,0.)));\n" +
        "    c.r += max(gx,0.)*(.8+amt); c.b += max(-gx,0.)*(.8+amt); c.g += abs(gx)*.25;\n" +
        "    vec2 g2 = floor(uv/(px*1.5)) + fract(time*8.3)*97.;\n" +
        "    float gr = rnd(g2);\n" +
        "    c = mix(c, vec3(.05,.62,.60), step(.90-.08*amt, gr)*.6);\n" +
        "    c += (rnd(g2+13.)-.5)*.18;\n" +
        "    c += step(.975-.04*amt, rnd(vec2(floor(uv.y*240.), t)))*(vec3(rnd(g2+5.))-.35)*.7;\n" +
        "    c *= 1. - .14*step(.5, fract(line*.5)); }\n" +
        "  else if(kind<21.5) c = dv(q, line, t, amt);\n" +
        "  else if(kind<22.5){\n" +   // rekam ulang tabung CRT
        "    vec2 o_ = uv-.5; vec2 cq = .5 + o_*(1.04 + .34*dot(o_,o_)*(.5+amt));\n" +
        "    float roll_ = fract(cq.y*1. - time*.23);\n" +
        "    c = soft(cq, 2.); c.r = soft(cq+vec2(px.x*2.5*amt,0.),2.).r; c.b = soft(cq-vec2(px.x*2.5*amt,0.),2.).b;\n" +
        "    c = vec3(Y(c)) + (c-Y(c))*pa.y;\n" +
        "    c += glow(cq,9.)*(.6+1.2*amt);\n" +
        "    float sl = .5+.5*cos(uv.y/px.y*2.0944);\n" +
        "    c *= 1. - .42*amt*(1.-sl);\n" +
        "    float tri = mod(floor(uv.x/px.x),3.);\n" +
        "    vec3 mask = tri<.5 ? vec3(1.18,.86,.86) : tri<1.5 ? vec3(.86,1.18,.86) : vec3(.86,.86,1.18);\n" +
        "    c *= mix(vec3(1.), mask, amt);\n" +
        "    c *= 1. + .12*smoothstep(.0,.2,roll_)*(1.-smoothstep(.2,.4,roll_));\n" +
        "    c = c*1.14 + .015;\n" +
        "    float edge_ = max(abs(cq.x-.5)-.47, abs(cq.y-.5)-.47);\n" +
        "    c *= 1. - smoothstep(-.05,.02,edge_);\n" +
        "    c += vec3(.05,.06,.08)*smoothstep(.35,0.,distance(uv,vec2(.22,.18)));\n" +
        "    c += n*.06; }\n" +
        "  else if(kind<23.5){\n" +   // smear vertikal CCD
        "    c = soft(q, 1.+pa.x*2.);\n" +
        "    float core = 0., side = 0.;\n" +
        "    for(int i=0;i<40;i++){ float y_ = (float(i)+.5)/40.;\n" +
        "      core += smoothstep(.90,1.0,Y(s(vec2(q.x,y_))));\n" +
        "      side += smoothstep(.90,1.0,Y(s(vec2(q.x-px.x*5.,y_)))) + smoothstep(.90,1.0,Y(s(vec2(q.x+px.x*5.,y_)))); }\n" +
        "    float k_ = .35+.9*amt;\n" +
        "    c += vec3(1.,.45,.92)*clamp(core*.22,0.,1.)*k_;\n" +
        "    c += vec3(.85,.05,.60)*clamp(side*.09,0.,.8)*k_;\n" +
        "    vec2 a_ = (q-.5)*vec2(asp,1.);\n" +
        "    vec3 gh = max(s(.5-(q-.5)*1.25)-.82, 0.) + max(s(.5-(q-.5)*.6)-.86, 0.);\n" +
        "    c += gh*vec3(.5,.8,.6)*1.6*amt*smoothstep(.7,.1,length(a_));\n" +
        "    float ring = 0.; for(int i=0;i<16;i++){ float an = float(i)*.3927; ring += step(.93, Y(s(q+vec2(cos(an),sin(an))*px*34.))); }\n" +
        "    c += vec3(.9,.25,.8)*smoothstep(0.,5.,ring)*.30*amt;\n" +
        "    c += glow8(q,7.)*(.9+1.5*amt);\n" +
        "    c += n*.07; }\n" +
        "  else if(kind<24.5){\n" +   // layar flip-out di depan adegan asli
        "    vec3 back = soft(q,7.)*.62;\n" +
        "    vec2 r_ = uv - vec2(.47,.50); float an = -.035; r_ = mat2(cos(an),-sin(an),sin(an),cos(an))*r_;\n" +
        "    vec2 half_ = vec2(.39,.36); vec2 in_ = r_/half_*.5+.5;\n" +
        "    float frame_ = max(abs(r_.x)-half_.x-.055, abs(r_.y)-half_.y-.065);\n" +
        "    float panel = max(abs(r_.x)-half_.x, abs(r_.y)-half_.y);\n" +
        "    c = back;\n" +
        "    c = mix(c, vec3(.17,.18,.20) + .12*(1.-uv.y) + n*.04, step(frame_,0.));\n" +
        "    if(panel<0.){ vec3 v = soft(in_,1.5); v = vec3(Y(v)) + (v-Y(v))*1.1; v = v*.92+.05;\n" +
        "      vec2 gp = fract(uv/(px*2.)); v *= 1. - .16*amt*step(.7, gp.x) - .10*amt*step(.7, gp.y);\n" +
        "      float moire = sin((uv.x*1.03+uv.y*.11)/px.x*1.9) * sin((uv.y-uv.x*.07)/px.y*1.7);\n" +
        "      v += vec3(moire*.6, -moire*.3, moire)*.07*amt;\n" +
        "      v += vec3(.75,.82,.95)*.22*amt*(1.-smoothstep(.0,.16, abs(r_.x*.8+r_.y - .14 - .03*sin(time*.6))));\n" +
        "      c = v; }\n" +
        "    c = mix(c, vec3(.02), step(abs(panel),.006));\n" +
        "    c = mix(c, vec3(.55,.57,.60), step(abs(frame_),.004));\n" +
        "    c += vec3(.9,.05,.02)*smoothstep(.012,.006,length((uv-vec2(.905,.20))*vec2(asp,1.)));\n" +
        "    c += n*.05; }\n" +
        "  else c = rig(q, t, amt);\n" +
        "  if(tco>0. && uv.y>.035 && uv.y<.095){\n" +   // timecode akurat per frame
        "    float fr = floor(time*30.); float ff = mod(fr,30.), ss = mod(floor(fr/30.),60.), mm = mod(floor(fr/1800.),60.);\n" +
        "    float x = (uv.x-.5)/(px.x*15.) + 5.5; float i = floor(x); vec2 g = vec2((fract(x)-.12)/.76, (uv.y-.04)/.05);\n" +
        "    float on = 0.;\n" +
        "    if(i>=0. && i<11.){\n" +
        "      if(abs(i-2.)<.5||abs(i-5.)<.5||abs(i-8.)<.5) on = step(abs(g.x-.5),.12)*(step(abs(g.y-.3),.08)+step(abs(g.y-.7),.08));\n" +
        "      else { float v = i<2.?0. : i<5.?mm : i<8.?ss : ff; float tens = (i<.5||abs(i-3.)<.5||abs(i-6.)<.5||abs(i-9.)<.5) ? 1. : 0.;\n" +
        "        on = seg7(g, tens>.5 ? floor(v/10.) : mod(v,10.)); }\n" +
        "      float sh = 0.;\n" +
        "      c = mix(c, vec3(.95), clamp(on,0.,1.)); } }\n" +
        "  if(bw>.5){ float y = Y(c);\n" +
        "    if(kind>4.5 && kind<5.5) y = smoothstep(.14,.82,y) + n*.10;\n" +
        "    else if(kind<2.5) y = (y-.5)*1.12+.5;\n" +
        "    c = vec3(y); }\n" +
        "  c *= 1.-out_;\n" +
        "  vec4 st = texture2D(stamp, uv); c = c*(1.-st.a) + st.rgb;\n" +
        "  gl_FragColor = vec4(clamp(c,0.,1.),1.);\n" +
        "}\n";

    private final int fx = link(VS, FS), copy = link(VS, BLIT);
    private static final String[] PN = {"pa", "pb", "pc", "pd"};

    private static int link(String v, String f) {
        int prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, compile(GLES20.GL_VERTEX_SHADER, v));
        GLES20.glAttachShader(prog, compile(GLES20.GL_FRAGMENT_SHADER, f));
        GLES20.glLinkProgram(prog);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException(GLES20.glGetProgramInfoLog(prog));
        return prog;
    }

    private static int compile(int type, String s) {
        int id = GLES20.glCreateShader(type);
        GLES20.glShaderSource(id, s);
        GLES20.glCompileShader(id);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException(GLES20.glGetShaderInfoLog(id));
        return id;
    }

    private final java.util.HashMap<String, Integer> locs = new java.util.HashMap<String, Integer>();
    private int loc(int prog, String n) {
        String k = prog + ":" + n;
        Integer i = locs.get(k);
        if (i == null) { i = GLES20.glGetUniformLocation(prog, n); locs.put(k, i); }
        return i;
    }
    private void f(int prog, String n, float v) { GLES20.glUniform1f(loc(prog, n), v); }

    private void bind(int prog, String name, int unit, int tex) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        GLES20.glUniform1i(loc(prog, name), unit);
    }

    private int attribFx = -2, attribCopy = -2;
    private void quad(int prog) {
        int a = prog == fx ? (attribFx == -2 ? attribFx = GLES20.glGetAttribLocation(prog, "p") : attribFx)
                : (attribCopy == -2 ? attribCopy = GLES20.glGetAttribLocation(prog, "p") : attribCopy);
        GLES20.glEnableVertexAttribArray(a);
        GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, QUAD);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    /** Setelan efek circuit (0..2): warna, pisah RGB, warp, noise, posterize, bleed, sobek. */
    final float[] knobs = {1, 1, 1, 1, 1, 1, 1};

    /** Palet A400: 0 acid green pink, 1 purple neon, 2 pale pink, 3 magenta blue streak. */
    int pal;
    /** 1 = sample keluar tepi dicerminkan (anti streak); 0 = clamp lama, khusus Hi8. */
    float edgeFix = 1;
    /** Parameter kind 21-24, volume suara 0..1.2, tampilkan timecode. */
    float[] fxp = new float[16];
    float level = 1;
    boolean timecode;
    /** Ukuran virtual (480p) supaya foto resolusi penuh polanya sama dengan preview; 0 = ikut target. */
    int vw, vh;

    /** Gambar ke framebuffer aktif; baris pertama = atas gambar. */
    void draw(int tex, int prev, int stamp, int kind, float amt, boolean bw, boolean fish,
              float seed, float time, int w, int h, float[] dna) {
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(fx);
        bind(fx, "prev", 2, prev);
        bind(fx, "stamp", 1, stamp);
        bind(fx, "tex", 0, tex);
        f(fx, "flip", -1);
        GLES20.glUniform2f(loc(fx, "px"), 1f / (vw > 0 ? vw : w), 1f / (vh > 0 ? vh : h));
        
        for (int i = 0; i < 4; i++)
            GLES20.glUniform4f(loc(fx, PN[i]), fxp[i * 4], fxp[i * 4 + 1], fxp[i * 4 + 2], fxp[i * 4 + 3]);
        f(fx, "lvl", level);
        f(fx, "tco", timecode ? 1 : 0);
        f(fx, "edgeFix", edgeFix);
        f(fx, "kind", kind);
        f(fx, "pal", pal);
        f(fx, "amt", amt);
        f(fx, "bw", bw ? 1 : 0);
        f(fx, "fish", fish ? 1 : 0);
        f(fx, "seed", seed);
        f(fx, "time", time);
        GLES20.glUniform4f(loc(fx, "dna"), dna[0], dna[1], dna[2], dna[3]);
        GLES20.glUniform4f(loc(fx, "k1"), knobs[0], knobs[1], knobs[2], knobs[3]);
        GLES20.glUniform3f(loc(fx, "k2"), knobs[4], knobs[5], knobs[6]);
        quad(fx);
    }

    /** Salin hasil ke layar atau video. */
    void blit(int tex, int rot, int w, int h) {
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(copy);
        bind(copy, "tex", 0, tex);
        f(copy, "flip", 1);
        f(copy, "rot", rot);
        quad(copy);
    }
}
