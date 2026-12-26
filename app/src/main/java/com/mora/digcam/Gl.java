package com.mora.digcam;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Satu shader untuk preview, foto, dan video supaya hasilnya sama. */
final class Gl {
    static final int OES = 0x8D65;
    private final int prog;
    private final boolean oes;
    /** Gangguan pita (0..1), dipakai saat layar disentuh ketika merekam. */
    float glitch;
    /** 1 = jalur ringan VHS/HP Lawas preview+rekam; foto/master tetap 0. */
    float lite;
    /** 1 = sample keluar tepi dicerminkan (anti streak); 0 = clamp lama, khusus Hi8. */
    float edgeFix = 1;
    /** Putar sumber saat HP direkam miring: 0 tidak, 1 = 90, 2 = 270. */
    float rot;
    /** Geser crop gyro EIS (satuan UV), diisi Renderer tiap frame. */
    float shiftX, shiftY;
    /** Tekstur hewan easter egg; 0 = tidak ada. */
    int zooTex;
    private static final FloatBuffer QUAD = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    static { QUAD.put(new float[]{-1,-1, 1,-1, -1,1, 1,1}).position(0); }

    private static final String VS =
        "attribute vec2 p; uniform float flip; varying vec2 uv;" +
        "void main(){ uv = vec2(p.x*.5+.5, .5 - p.y*.5*flip); gl_Position = vec4(p,0.,1.); }";

    private static final String FS_BODY =
        "precision highp float; varying vec2 uv;\n" +
        "uniform sampler2D stamp, zoo; uniform float zooOn; uniform vec4 k0, k1, k2; uniform mat4 tm; uniform vec2 crop, px, shift; uniform float mirror, seed, rot, edgeFix;\n" +
        "uniform vec3 shadow, light;\n" +
        "uniform float curve,gain,chroma,fringe,smear,barrel,flashfx,night,tape,halation,pixel,fisheye,dust,weave,poster,beauty,glitch,style,samt,protect;\n" +
        "uniform float contrast,sat,bright,temp,tint,fade,grain,vig,aber,bloom,sharp,soft,scan,leak,mono,needBlur,lite;\n" +
        "vec3 src(vec2 q){ vec2 q0 = q; if(rot>.5) q = rot<1.5 ? vec2(q.y, 1.-q.x) : vec2(1.-q.y, q.x); vec2 c = .5 + shift + (q-.5)*crop; if(mirror>.5) c.x = 1.-c.x; if(edgeFix>.5) c = 1.-abs(1.-mod(c,2.)); vec3 f_ = FETCH; if(zooOn>.5){ vec4 z = texture2D(zoo, q0); f_ = f_*(1.-z.a) + z.rgb; } return f_; }\n" +
        "float rnd(vec2 q){ vec2 p = fract((q+seed)*vec2(123.34,456.21)); p += dot(p, p+45.32); return fract(p.x*p.y); }\n" +
        "float Lm(vec3 c){ return dot(c, vec3(.299,.587,.114)); }\n" +
        "bool is(float k){ return abs(style-k)<.5; }\n" +
        "vec3 disc(vec2 q, float r){ vec3 g = src(q); float taps = mix(12.,8.,lite);\n" +
        "  for(int i=0;i<12;i++){ if(float(i)<taps){ float a = float(i)*.5236 + .3; float k = mod(float(i),2.)<.5 ? .5 : 1.;\n" +
        "    g += src(q + vec2(cos(a),sin(a))*px*r*k); } }\n" +
        "  return g/(taps+1.); }\n" +
        "vec3 heat(float l){ l = clamp(l,0.,1.)*5.;\n" +
        "  if(l<1.) return mix(vec3(0.,0.,.08), vec3(.10,.05,.85), l);\n" +
        "  if(l<2.) return mix(vec3(.10,.05,.85), vec3(.90,.05,.75), l-1.);\n" +
        "  if(l<3.) return mix(vec3(.90,.05,.75), vec3(1.,.15,.02), l-2.);\n" +
        "  if(l<4.) return mix(vec3(1.,.15,.02), vec3(1.,.92,.05), l-3.);\n" +
        "  return mix(vec3(1.,.92,.05), vec3(1.), l-4.); }\n" +
        "float glyph(float n, vec2 p){ p = floor(p*vec2(5.,5.));\n" +
        "  if(p.x<0.||p.x>4.||p.y<0.||p.y>4.) return 0.;\n" +
        "  return mod(floor(n/exp2(p.x + 5.*p.y)), 2.); }\n" +
        "float dots(vec2 p, float a, float v){ mat2 m = mat2(cos(a),-sin(a),sin(a),cos(a));\n" +
        "  vec2 g = fract(m*p)-.5; return 1.-smoothstep(-.08,.08, length(g) - sqrt(clamp(v,0.,1.))*.68); }\n" +
        "float hs(vec2 q){ vec2 p = fract(q*vec2(234.34,435.345)); p += dot(p, p+34.23); return fract(p.x*p.y); }\n" +
        "float vno(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.-2.*f);\n" +
        "  return mix(mix(hs(i), hs(i+vec2(1.,0.)), f.x), mix(hs(i+vec2(0.,1.)), hs(i+vec2(1.,1.)), f.x), f.y); }\n" +
        "float by2(vec2 a){ a = floor(a); return fract(a.x*.5 + a.y*a.y*.75); }\n" +
        "float bayer(vec2 a){ return by2(.5*a)*.25 + by2(a); }\n" +
        "void main(){\n" +
        "  vec3 lum = vec3(.299,.587,.114);\n" +
        "  float hw = px.x/px.y;\n" +
        "  vec2 p = uv;\n" +
        "  if(weave>0.) p += (vec2(rnd(vec2(3.,1.)), rnd(vec2(5.,2.)))-.5)*.007*weave;\n" +
        "  vec2 o = p-.5;\n" +
        "  vec2 q = .5 + o*(1.+barrel*dot(o,o)*2.)/(1.+barrel);\n" +
        "  float rad = 0.;\n" +
        "  if(fisheye>0.){ rad = length(o*vec2(1.,hw))*2.; q = .5 + o*mix(1., .55+.45*rad*rad, fisheye); }\n" +
        "  vec2 blocks = vec2(pixel, pixel*hw);\n" +
        "  if(pixel>0.) q = (floor(q*blocks)+.5)/blocks;\n" +
        "  if(scan>0.) q.x += (rnd(vec2(floor(q.y*240.),1.))-.5)*.006*scan;\n" +
        "  float band = 0.;\n" +
        "  if(scan>.5){ band = 1.-smoothstep(0.,.03,abs(uv.y-fract(seed*.0103))); q.x += band*.025*(rnd(vec2(floor(uv.y*480.),2.))-.5); }\n" +
        "  if(tape>0.){ q.x += sin(q.y*55.+seed)*.0016*tape;\n" +
        "    if(uv.y>.965) q.x += .06*tape*(rnd(vec2(floor(uv.y*480.),5.))-.3); }\n" +
        "  if(glitch>0.){ float row = floor(uv.y*22.);\n" +
        "    if(rnd(vec2(row,9.)) < glitch*.55) q.x += (rnd(vec2(row,11.))-.5)*.25*glitch;\n" +
        "    q.x += sin(uv.y*240.+seed)*.004*glitch;\n" +
        "    q.y = fract(q.y + .07*step(.6, rnd(vec2(2.,4.)))*glitch); }\n" +
        "  if(is(12.)){ vec2 k = (q-.5)*vec2(1.,hw); float a = atan(k.y,k.x), r = length(k);\n" +
        "    a = abs(mod(a, 1.0472) - .5236);\n" +
        "    vec2 kq = .5 + r*vec2(cos(a),sin(a))*vec2(1.,1./hw);\n" +
        "    q = mix(q, 1.-abs(1.-mod(kq,2.)), samt); }\n" +
        "  if(is(15.) && uv.x<.5) q = mix(q, vec2(.25,.5) + (q-vec2(.25,.5))*.72, samt);\n" +
        "  vec2 cs = px*max(k0.y, 1.);\n" +
        "  if(is(23.)) q = (floor(q/cs)+.5)*cs;\n" +
        "  if(is(26.)){ float m = k0.x;\n" +
        "    if(m>4.5 && m<5.5){ vec2 d = (q-.5)*vec2(1.,hw); float a = atan(d.x,-d.y);\n" +
        "      q = mix(q, vec2(a/6.2832+.5, 1.-clamp(length(d)*1.5,0.,1.)), samt); }\n" +
        "    if(m>11.5 && m<12.5) q = .5 + (q-.5)*(1.-.45*samt);\n" +
        "    if(m>14.5 && m<15.5) q.x += sin(floor(q.y*96.)*.19 + seed*.3)*.055*samt;\n" +
        "    if(m>15.5 && m<16.5) q.x += (step(.5, fract(seed*.125))-.5)*.036*(1.-abs(q.y-.5))*samt;\n" +
        "    if(m>18.5 && m<19.5) q.x += sin(q.y*9. + seed*.55)*.032*samt;\n" +
        "    if(m>20.5) q.x += (step(.5, fract(uv.x/(px.x*7.)))-.5)*.022*samt; }\n" +
        "  if(is(27.)){ float m = k0.x;\n" +
        "    if(m>.5 && m<1.5) q.x += (step(.5, fract(uv.y/(px.y*4.)))-.5)*.022*samt;\n" +
        "    if(m>1.5 && m<2.5){ vec2 d = q-.5; q = .5 + vec2(d.x*.999 - d.y*.035, d.x*.035 + d.y*.999)*(1.03 + d.y*.05); }\n" +
        "    if(m>3.5 && m<4.5){ vec2 d = q-.5; q = .5 + d*(1. + dot(d,d)*.22); } }\n" +
        "  vec3 c = src(q);\n" +
        "  if(aber>0. || glitch>0.){ vec2 d = o*aber*2. + vec2(aber*scan + .012*glitch, 0.); c.r = src(q+d).r; c.b = src(q-d).b; }\n" +
        "  vec3 c0 = c;\n" +
        "  vec2 ox = vec2(px.x*1.3,0.), oy = vec2(0.,px.y*1.3);\n" +
        "  vec3 blur = needBlur>.5 ? (src(q+ox)+src(q-ox)+src(q+oy)+src(q-oy))*.25 : c;\n" +
        "  c = mix(c, blur, protect*.30*(1.-smoothstep(.02,.08,distance(c,blur))));\n" +
        "  c += (c-blur)*sharp*1.6;\n" +
        "  c = mix(c, blur, soft);\n" +
        "  float edge2 = smoothstep(.05,.36,dot(o,o));\n" +
        "  if(is(1.)) c = mix(c, disc(q, 11.), edge2*samt);\n" +
        "  if(is(20.)) c = mix(c, disc(q, 4.+14.*edge2), smoothstep(.02,.22,dot(o,o))*samt*(k1.x>0. ? k1.x : 1.));\n" +
        "  if(is(2.)) c = mix(c, disc(q, 5.+9.*edge2), samt);\n" +
        "  if(is(13.)){ float t = abs((uv.y-.46)*hw*.9 + (uv.x-.5)*.35); float b = smoothstep(.06,.34,t)*samt;\n" +
        "    vec2 sw = vec2(-o.y, o.x)*.035*b;\n" +
        "    c = mix(c, (disc(q, 15.*b) + disc(q+sw, 8.*b) + disc(q-sw, 8.*b))/3., clamp(b*1.6,0.,1.)); }\n" +
        "  if(is(15.)) c = mix(c, disc(q, 14.), (1.-smoothstep(.0,.09,abs(uv.x-.5)))*samt);\n" +
        "  if(is(26.)){ float m = k0.x;\n" +
        "    if(m<.5){ float wgt = smoothstep(.02,.2,dot(o,o)); vec3 s_ = c; vec2 d = (q-.5)*vec2(1.,hw);\n" +
        "      for(int i=1;i<7;i++){ float a = float(i)*.016; float ca = cos(a), sa = sin(a);\n" +
        "        s_ += src(.5 + vec2(d.x*ca-d.y*sa, d.x*sa+d.y*ca)*vec2(1.,1./hw)) + src(.5 + vec2(d.x*ca+d.y*sa, -d.x*sa+d.y*ca)*vec2(1.,1./hw)); }\n" +
        "      c = mix(c, s_/13., wgt*samt); }\n" +
        "    else if(m<2.5){ vec3 g = vec3(0.);\n" +
        "      for(int i=0;i<16;i++){ float a = float(i)*.3927; vec2 d = vec2(cos(a),sin(a))*px;\n" +
        "        g += max(src(q+d*17.)-.6, 0.); if(m>1.5) g -= max(src(q+d*9.)-.6, 0.)*.6; }\n" +
        "      c = mix(c, disc(q,6.), .45*samt); c += max(g,0.)*(1./16.)*3.4*samt; }\n" +
        "    else if(m<3.5){ float f = 0.;\n" +
        "      for(int i=1;i<14;i++){ float k = float(i); vec2 a = vec2(px.x, px.y)*k*6.; vec2 b = vec2(a.x, -a.y);\n" +
        "        f += (max(Lm(src(q+a))-.76,0.) + max(Lm(src(q-a))-.76,0.) + max(Lm(src(q+b))-.76,0.) + max(Lm(src(q-b))-.76,0.))*(1.-k/14.); }\n" +
        "      c += vec3(1.,.97,.9)*f*.8*samt; }\n" +
        "    else if(m<4.5) c = mix(c, disc(q,13.), smoothstep(.09,.28,abs(uv.y-.55))*samt);\n" +
        "    else if(m>10.5 && m<11.5) c = mix(c, disc(q,15.), smoothstep(.06,.34,abs((uv.x-.42)+(uv.y-.5)*.8))*samt);\n" +
        "    else if(m>12.5 && m<13.5){ vec3 tr = vec3(0.);\n" +
        "      for(int i=1;i<22;i++){ float k = float(i); vec3 t = src(q + vec2(px.x*k*8., px.y*k*1.5)); tr = max(tr, t*step(.68,Lm(t))*(1.-k/23.)); }\n" +
        "      c = max(c*(1.-.25*samt), tr*samt); }\n" +
        "    else if(m>13.5 && m<14.5){ vec3 s_ = vec3(0.);\n" +
        "      for(int i=0;i<15;i++) s_ += src(q + vec2(px.x*(float(i)-7.)*1.5, px.y*(float(i)-7.)*8.));\n" +
        "      c = mix(c, s_/15., samt); } }\n" +
        "  if(is(10.)){ float th = .62 - .22*samt;\n" +
        "    if(Lm(c)>th){ vec3 top = c;\n" +
        "      for(int i=1;i<28;i++){ vec3 t = src(q - vec2(0., px.y*float(i)*6.)); if(Lm(t)<th) break; top = t; }\n" +
        "      c = mix(c, top, samt); } }\n" +
        "  if(is(16.)){ vec2 bs = vec2(px.x*9., px.y*9.); vec2 mid = (floor(q/bs)+.5)*bs; vec3 b = src(mid);\n" +
        "    vec3 j = vec3(Lm(c)) + (b - Lm(b)); j = mix(j, b, .25); c = mix(c, floor(j*22.+.5)/22., samt); }\n" +
        // halus kulit: rata-rata tetangga yang warnanya mirip, hanya di warna kulit
        "  if(beauty>0.){ vec3 s = c0; float n = 1.;\n" +
        "    for(int i=0;i<8;i++){ if(float(i)<mix(8.,6.,lite)){ float a = float(i)*.785398;\n" +
        "      vec3 t = src(q + vec2(cos(a),sin(a))*px*(mod(float(i),2.)<.5 ? 3. : 6.5));\n" +
        "      float k = max(0., 1.-distance(t,c0)*5.); s += t*k; n += k; } }\n" +
        "    float skin = smoothstep(.02,.11,c0.r-c0.b) * smoothstep(-.02,.04,c0.r-c0.g) * smoothstep(.16,.36,c0.r);\n" +
        "    c = mix(c, s/n + (c0-blur)*.2, beauty*skin);\n" +
        "    c += vec3(.03,.018,.015)*beauty*skin; }\n" +
        "  if(tape>0.){ vec3 cb = lite>.5 ? (src(q-ox*3.)+src(q+ox*9.))*.5 : (src(q-ox*3.)+src(q+ox*5.)+src(q+ox*10.))/3.;\n" +
        "    c = mix(c, vec3(dot(c,lum)) + (cb - dot(cb,lum)), tape); }\n" +
        "  float edge = smoothstep(.12,.45, abs(dot(blur-c, vec3(.33))) + max(dot(blur,vec3(.33))-.75,0.));\n" +
        "  c += vec3(.10,-.03,.16)*edge*fringe;\n" +
        "  if(bloom>0. || halation>0.){ vec3 g = vec3(0.); float hg = 0.;\n" +
        "    float bt = mix(12.,8.,lite);\n" +
        "    for(int i=0;i<12;i++){ if(float(i)<bt){ float a = float(i)*.5236; float r = mod(float(i),2.)<.5 ? 7. : 16.;\n" +
        "      vec3 t = src(q+vec2(cos(a),sin(a))*px*r); g += max(t-.66, 0.); hg += max(dot(t,lum)-.72, 0.); } }\n" +
        "    c += g/bt*bloom*2.4;\n" +
        "    c += vec3(1.,.22,.08)*hg/bt*halation*2.6*(1.-smoothstep(.7,1.,dot(c,lum))); }\n" +
        "  if(is(14.)){ float f = 0.;\n" +
        "    for(int i=1;i<17;i++){ float k = float(i); vec2 d = vec2(px.x*k*11., 0.);\n" +
        "      f += (max(Lm(src(q+d))-.74,0.) + max(Lm(src(q-d))-.74,0.)) * (1.-k/17.); }\n" +
        "    c += vec3(.22,.45,1.)*f*.55*samt; }\n" +
        "  if(smear>0.){ float s = 0.;\n" +
        "    float sn = mix(8.,5.,lite);\n" +
        "    for(int i=1;i<9;i++){ if(float(i)<=sn){ vec2 k = vec2(0.,px.y*float(i)*mix(22.,35.,lite));\n" +
        "      s += max(dot(src(q+k),vec3(.33))-.9,0.) + max(dot(src(q-k),vec3(.33))-.9,0.); } }\n" +
        "    c += vec3(.75,.8,1.)*s*.22*smear*mix(1.,1.35,lite); }\n" +
        "  if(flashfx>0.){ float r2 = dot(o*vec2(1.,.85),o*vec2(1.,.85));\n" +
        "    c *= mix(1., 1.20 - smoothstep(.04,.55,r2)*.55, flashfx); }\n" +
        "  c *= gain;\n" +
        "  c = clamp(c,0.,1.);\n" +
        "  c = mix(c, c*c*(3.-2.*c), curve);\n" +
        "  c = (c-.5)*contrast + .5 + bright;\n" +
        "  float l = dot(c, lum);\n" +
        "  c = mix(vec3(l), c, sat*(1.-mono));\n" +
        "  c.r += temp*.6; c.b -= temp*.6; c.g -= tint*.4; c.r += tint*.2;\n" +
        "  float w = clamp(l,0.,1.);\n" +
        "  c += shadow*(1.-w)*(1.-w) + light*w*w;\n" +
        "  c = c*(1.-fade) + fade*.9;\n" +
        // bagian terang digulung halus seperti film, tidak langsung putih polos
        "  if(curve>0.){ vec3 over = max(c-.8, 0.); c = min(c, .8) + .2*(1.-exp(-over*7.)); }\n" +
        "  if(leak>0.){ float k = smoothstep(.75,0.,distance(uv, vec2(1.05, .2+.6*fract(seed*.37))));\n" +
        "    c = 1.-(1.-clamp(c,0.,1.))*(1.-vec3(1.,.42,.12)*k*leak*.85); }\n" +
        "  c *= 1. - vig*smoothstep(.12,.55,dot(o,o));\n" +
        "  if(protect>0.){ float sk = smoothstep(.02,.11,c0.r-c0.b) * smoothstep(-.02,.04,c0.r-c0.g) * smoothstep(.16,.36,c0.r);\n" +
        "    c = mix(c, mix(c, c0, .30), sk*protect); }\n" +
        "  if(poster>0.){ vec2 cp = floor(q*blocks); float y = dot(c,lum) + (mod(cp.x+cp.y,2.)-.5)*.16;\n" +
        "    float lv = floor(clamp(y,0.,.999)*4.);\n" +
        "    vec3 pal = lv<1. ? vec3(.07,.16,.10) : lv<2. ? vec3(.21,.34,.20) : lv<3. ? vec3(.50,.62,.26) : vec3(.80,.87,.55);\n" +
        "    c = mix(c, pal, poster); }\n" +
        "  else if(pixel>0.) c = floor(c*28.+.5)/28.;\n" +
        "  vec2 cell = floor(uv/px);\n" +
        "  float yy = clamp(Lm(c),0.,1.);\n" +
        "  if(is(3.)) c = mix(c, heat(yy*1.08 + (Lm(blur)-yy)*.2 + (rnd(cell+3.)-.5)*.05), samt);\n" +
        "  if(is(4.)){ vec3 x = clamp(c,0.,1.); vec3 n4;\n" +
        "    n4.r = x.r*x.r*(3.-2.*x.r); n4.g = smoothstep(-.05,.95,x.g); n4.b = x.b*.55+.20;\n" +
        "    n4 = mix(n4, n4*vec3(1.05,1.08,.82), yy); c = mix(c, n4, samt); }\n" +
        "  if(is(5.)){ float fol = smoothstep(-.05,.07, c.g - max(c.r*.92, c.b));\n" +
        "    fol = max(fol, smoothstep(.02,.12, min(c.g,c.r) - c.b)*.55*step(c.r*.8, c.g));\n" +
        "    vec3 red = vec3(yy*1.1+.24, yy*.22, yy*.55+.08);\n" +
        "    vec3 sky = c*vec3(.75,.98,1.12);\n" +
        "    c = mix(c, mix(sky, red, fol), samt); }\n" +
        "  if(is(6.)){ vec3 bl = mix(vec3(.02,.11,.28), vec3(.90,.93,.90), smoothstep(.04,.92,yy));\n" +
        "    c = mix(c, bl + (rnd(floor(uv/(px*2.))+5.)-.5)*.05, samt); }\n" +
        "  if(is(7.)){ float oval = smoothstep(.12,.42, dot(o*vec2(1.,.9),o*vec2(1.,.9)));\n" +
        "    vec3 ag = yy*vec3(.90,.93,.97) + .05 + .10*smoothstep(.45,.0,abs(uv.x+uv.y*.6-.75));\n" +
        "    c = mix(c, ag*(1.-.85*oval), samt); }\n" +
        "  if(is(8.)){ vec2 big8 = uv*vec2(1.,hw)*7.; vec2 i8 = floor(big8), f8 = fract(big8); f8 = f8*f8*(3.-2.*f8);\n" +
        "    float m8 = mix(mix(rnd(i8), rnd(i8+vec2(1.,0.)), f8.x), mix(rnd(i8+vec2(0.,1.)), rnd(i8+vec2(1.,1.)), f8.x), f8.y);\n" +
        "    vec3 tin = mix(vec3(.08,.06,.04), vec3(.82,.76,.63), smoothstep(.03,.95,yy)) * (.86+.28*m8);\n" +
        "    float e8 = smoothstep(.34,.50, max(abs(o.x),abs(o.y)) + (m8-.5)*.10);\n" +
        "    c = mix(c, tin*(1.-.9*e8), samt); }\n" +
        "  if(is(9.)){ vec2 g9 = uv*vec2(1.,hw)*105.;\n" +
        "    float pink = dots(g9, .26, (1.-c.g)*.95), blue = dots(g9, 1.31, (1.-c.r)*.95);\n" +
        "    vec3 pap = vec3(.95,.93,.86);\n" +
        "    pap *= mix(vec3(1.), vec3(.98,.30,.55), pink); pap *= mix(vec3(1.), vec3(.10,.38,.75), blue);\n" +
        "    c = mix(c, pap, samt); }\n" +
        "  if(is(11.)){ vec2 cs = vec2(1./72., 1./(72.*hw)); vec2 mid = (floor(uv/cs)+.5)*cs;\n" +
        "    vec3 tc = src(.5 + (mid-.5)); float v = clamp(Lm(tc)*1.15,0.,1.);\n" +
        "    float n = v<.12 ? 0. : v<.24 ? 4096. : v<.36 ? 131200. : v<.48 ? 4329476. : v<.60 ? 4532785. : v<.72 ? 15255086. : v<.84 ? 13195790. : 11512810.;\n" +
        "    vec2 gp = (fract(uv/cs)-.5)*1.15+.5;\n" +
        "    vec3 ink = mix(vec3(.25,1.,.45), tc*1.4, .6);\n" +
        "    c = mix(c, ink*glyph(n, gp) + vec3(.01,.03,.02), samt); }\n" +
        "  if(is(17.)){ c = vec3(floor(clamp(Lm(c),0.,1.)*7.+.5)/7.); }\n" +
        "  yy = clamp(Lm(c),0.,1.);\n" +
        "  if(is(21.)){ float sp = k2.w, ed = k1.w;\n" +
        "    float y = clamp(yy + (vno(uv*vec2(1.,hw)*260.)-.5)*k0.w, 0., 1.);\n" +
        "    if(sp>.5 && sp<1.5) y = y<.55 ? y : 1.1-y;\n" +
        "    if(sp>1.5 && sp<2.5) y = clamp(y + (vno(uv*vec2(1.,hw)*95.)-.5)*.34, 0., 1.);\n" +
        "    vec3 t = y<.5 ? mix(k0.rgb, k1.rgb, y*2.) : mix(k1.rgb, k2.rgb, y*2.-1.);\n" +
        "    if(sp>2.5 && sp<3.5){ float n = vno(uv*vec2(1.,hw)*7. + vno(uv*23.)*.9); t = mix(t, vec3(.93,.9,.82), (1.-smoothstep(.004,.014,abs(n-.5)))*.85); }\n" +
        "    if(sp>3.5){ float n = vno(uv*vec2(1.,hw)*4.+3.); t = mix(t, t*vec3(1.25,.72,1.05), smoothstep(.55,.75,n)); t = mix(t, t*vec3(.7,1.05,.8), smoothstep(.6,.82,vno(uv*6.+11.))); }\n" +
        "    float wob = vno(uv*vec2(14.,19.))-.5;\n" +
        "    if(ed>.5 && ed<1.5) t *= 1. - .85*smoothstep(.40,.50, max(abs(o.x),abs(o.y)) + wob*.10);\n" +
        "    if(ed>1.5 && ed<2.5){ float e = max(abs(o.x)*1.05, abs(o.y)) + (vno(uv*vec2(7.,46.))-.5)*.08; t = mix(t, vec3(.93,.90,.82), smoothstep(.425,.448,e)); }\n" +
        "    if(ed>2.5 && ed<3.5 && max(abs(o.x),abs(o.y))>.455) t = vec3(.95,.94,.90);\n" +
        "    if(ed>3.5) t = mix(t, k0.rgb*.35, smoothstep(.40,.53, length(o*vec2(1.12,1.))));\n" +
        "    c = mix(c, t, samt); }\n" +
        "  if(is(22.)) c = mix(c, clamp(vec3(dot(c,k0.rgb)+k0.w, dot(c,k1.rgb)+k1.w, dot(c,k2.rgb)+k2.w), 0., 1.), samt);\n" +
        "  if(is(23.)){ float m = k0.x; vec2 id = floor(uv/cs), f = fract(uv/cs)-.5; float dt = bayer(id)-.47; vec3 t = c; float y = yy;\n" +
        "    if(m<.5) t = mix(k1.rgb, k2.rgb, step(.5, y + dt*.9));\n" +
        "    else if(m<1.5){ vec3 x = c + dt*.55; t = vec3(0.); float best = dot(x,x);\n" +
        "      float e1 = distance(x, vec3(.33,1.,1.)), e2 = distance(x, vec3(1.,.33,1.)), e3 = distance(x, vec3(1.));\n" +
        "      best = sqrt(best); if(e1<best){ best = e1; t = vec3(.33,1.,1.); } if(e2<best){ best = e2; t = vec3(1.,.33,1.); } if(e3<best) t = vec3(1.); }\n" +
        "    else if(m<2.5) t = floor(clamp(c + dt*.45, 0., 1.)*2.+.5)*.5;\n" +
        "    else if(m<4.5){ float lv = floor(clamp(y+dt*.28,0.,.999)*4.);\n" +
        "      t = m<3.5 ? (lv<1. ? vec3(.06,.22,.06) : lv<2. ? vec3(.19,.38,.19) : lv<3. ? vec3(.55,.67,.06) : vec3(.74,.86,.20)) : vec3(lv*.31, 0., 0.); }\n" +
        "    else if(m<5.5) t = vec3(step(.5, (y-.5)*1.35 + .5 + (hs(id)-.5)*.55));\n" +
        "    else if(m<6.5){ t = floor(c*4.+.5)*.25; float r = length(f);\n" +
        "      t *= 1. - (f.x+f.y)*.75*step(r,.32)*step(.22,r) + .10*step(r,.22) - .3*step(.45, max(abs(f.x),abs(f.y))); }\n" +
        "    else if(m<7.5){ float x = 1.-smoothstep(.09,.22, min(abs(f.x-f.y), abs(f.x+f.y))); t = mix(vec3(.91,.88,.80), floor(c*6.+.5)/6., x); }\n" +
        "    else if(m<8.5) t = mix(vec3(.05,.05,.07), vec3(.95,.94,.88), step(length(f),.34)*step(.45, y+dt*.6));\n" +
        "    else if(m<9.5) t = mix(vec3(.86,.77,.56), vec3(.09,.07,.05), step(abs(f.x),.2)*step(abs(f.y),.36)*step(y+dt*.5,.55));\n" +
        "    else t = mix(vec3(.07), floor(c*5.+.5)*.2*1.1, 1.-smoothstep(.42,.5,length(f)));\n" +
        "    c = mix(c, t, samt); }\n" +
        "  if(is(24.)){ float m = k0.x; vec3 t = c; vec2 hp = uv*vec2(1.,hw)*max(k0.y,20.);\n" +
        "    if(m<.5) t = mix(k2.rgb, k1.rgb, dots(hp, .78, (1.-yy)*1.05));\n" +
        "    else if(m<1.5){ t = k2.rgb; t *= mix(vec3(1.), vec3(.05,.72,.90), dots(hp, .26, (1.-c.r)*.92));\n" +
        "      t *= mix(vec3(1.), vec3(.92,.08,.55), dots(hp, 1.31, (1.-c.g)*.92)); t *= mix(vec3(1.), vec3(1.,.91,.04), dots(hp, 0., (1.-c.b)*.92)); }\n" +
        "    else if(m<2.5){ float y = smoothstep(.33,.63, yy + (hs(floor(uv/px))-.5)*.3);\n" +
        "      y *= 1. - .28*step(.982, hs(vec2(floor(uv.x/(px.x*2.)),3.))); y *= 1. - .6*smoothstep(.44,.52,max(abs(o.x),abs(o.y)));\n" +
        "      t = mix(k1.rgb, k2.rgb, y); }\n" +
        "    else if(m<3.5){ float y = step(.5, yy*1.12 + bayer(floor(uv/(px*2.2)))-.5);\n" +
        "      y = max(y, smoothstep(.5,.75,vno(vec2(uv.x*7.,1.)))*.5); t = mix(k1.rgb, k2.rgb, y); }\n" +
        "    else { float row = floor(uv.y/(px.y*3.)); float y = step(.5, yy + bayer(vec2(floor(uv.x/(px.x*2.)), row))-.5);\n" +
        "      y = hs(vec2(row, floor(seed*.2)))>.965 ? 1. : y; t = mix(k1.rgb, k2.rgb, y); }\n" +
        "    c = mix(c, t, samt); }\n" +
        "  if(is(25.)){ float m = k0.x; vec2 ex = vec2(px.x*1.7,0.), ey = vec2(0.,px.y*1.7);\n" +
        "    vec2 gr = vec2(Lm(src(q+ex))-Lm(src(q-ex)), Lm(src(q+ey))-Lm(src(q-ey)));\n" +
        "    float e = smoothstep(.04,.17, length(gr)); vec3 t;\n" +
        "    if(m<.5) t = mix(k2.rgb, k1.rgb, e) + k1.rgb*e*.35;\n" +
        "    else if(m<1.5){ vec3 f = floor(clamp(c*1.08,0.,1.)*4.+.5)*.25; float g = Lm(f); t = mix(mix(vec3(g), f, 1.35), k1.rgb, e); }\n" +
        "    else if(m<2.5){ vec2 gd = abs(fract(uv*vec2(1.,hw)*14.)-.5); float grid = step(.47, max(gd.x,gd.y))*.22;\n" +
        "      t = mix(k2.rgb, k1.rgb, clamp(e + grid + smoothstep(.6,1.,yy)*.25, 0., 1.)); }\n" +
        "    else if(m<3.5){ float l = Lm(blur); float band = 1.-smoothstep(.04,.14, abs(fract(l*9.)-.5));\n" +
        "      t = k2.rgb + heat(1.-uv.y*.9)*max(band, e*.5); }\n" +
        "    else { vec2 cc = px*8.; vec2 mid = (floor(uv/cc)+.5)*cc; vec3 tc = src(mid); vec2 f = fract(uv/cc)-.5;\n" +
        "      f.y += (Lm(tc)-.5)*.6; t = k2.rgb + tc*1.25*(1.-smoothstep(.18,.3,length(f))); }\n" +
        "    c = mix(c, t, samt); }\n" +
        "  if(is(26.)){ float m = k0.x; float rr = length(o*vec2(1.,hw)); float ring = min(1.,hw)*.47;\n" +
        "    if(m>5.5 && m<6.5){ float r = length((uv-vec2(.5,1.05))*vec2(1.,hw)); float a = (r - hw*.62)/.16;\n" +
        "      if(a>0. && a<1.) c += (.5+.5*cos(6.2832*(a*.85 + vec3(0.,.67,.33))))*.34*sin(a*3.1416)*samt; }\n" +
        "    if(m>6.5 && m<7.5) c = mix(c, disc(q,9.)*vec3(1.12,.72,1.02), smoothstep(.17,.34,rr)*samt);\n" +
        "    if(m>7.5 && m<8.5) c *= mix(vec3(1.), vec3(1.05,.56,.38), smoothstep(.62,.05,uv.y)*samt);\n" +
        "    if(m>8.5 && m<9.5){ float b = smoothstep(-.03,.14, c.b-c.r); c = mix(c, c*vec3(.45,.72,1.06), b*samt); }\n" +
        "    if((m>11.5 && m<12.5) || (m>16.5 && m<17.5) || m>19.5 && m<20.5){ float cut = smoothstep(ring-.02, ring+.02, rr);\n" +
        "      if(m>16.5 && m<17.5) c *= mix(1., 1.25 - rr*rr*5., samt);\n" +
        "      if(m>19.5){ c += step(.9965, hs(floor(uv/(px*3.)))) * (1.-smoothstep(.2,.55,yy)) * samt; }\n" +
        "      c = mix(c, vec3(.01), cut*samt); } }\n" +
        "  if(is(27.)){ float m = k0.x; vec3 t = c;\n" +
        "    if(m<.5){ vec2 bs = px*11.; vec3 b_ = src((floor(q/bs)+.5)*bs); float hit = step(.45, hs(floor(q/bs)+floor(seed*.25)));\n" +
        "      t = floor(mix(c, b_, .35+.6*hit)*18.+.5)/18.; }\n" +
        "    else if(m>1.5 && m<2.5){ for(int i=0;i<4;i++){ float fi = float(i); vec2 d = (uv - vec2(.1+.27*fi, .96+.03*hs(vec2(fi,2.))))*vec2(1.,hw);\n" +
        "        t *= smoothstep(.078,.092, length(d*vec2(1.15,1.))); } t = t*.86 + .03; }\n" +
        "    else if(m>2.5 && m<3.5){ float row = floor(uv.y*220.); float n = hs(vec2(row, floor(seed*.5)));\n" +
        "      if(n>.93){ float x0 = hs(vec2(row,7.)); float k = step(x0,uv.x)*step(uv.x, x0+.3); t = mix(t, vec3(rnd(floor(uv/(px*2.)))*.5+.55), k*.85); } }\n" +
        "    else if(m>3.5 && m<4.5){ float tri = mod(floor(uv.x/(px.x*3.)),3.); t *= (tri<.5 ? vec3(1.25,.75,.75) : tri<1.5 ? vec3(.75,1.25,.75) : vec3(.75,.75,1.25));\n" +
        "      t *= .72 + .42*step(.45, fract(uv.y/(px.y*4.))); t *= 1. - smoothstep(.44,.52,max(abs(o.x),abs(o.y))); }\n" +
        "    else if(m>4.5 && m<5.5){ float b = floor(uv.x*7.); vec3 bar = vec3(1.-step(.5,mod(floor(b/2.),2.)), 1.-step(3.5,b), 1.-step(.5,mod(b,2.)))*.78;\n" +
        "      t = uv.y<.66 ? mix(bar, c, .22) : uv.y<.74 ? vec3(uv.x) : c; }\n" +
        "    else if(m>5.5 && m<6.5) t = mix(vec3(.02,.04,.72), vec3(yy), .16);\n" +
        "    else if(m>6.5 && m<7.5){ float n = rnd(floor(uv/(px*2.))); float bar = 1.-smoothstep(0.,.12, abs(uv.y-fract(seed*.031)));\n" +
        "      t = mix(vec3(yy), vec3(n), .34 + .4*bar); }\n" +
        "    else if(m>7.5){ vec2 d = o*vec2(1.,hw); float r = length(d); float a = fract(atan(d.x,-d.y)/6.2832 + 1.);\n" +
        "      t = vec3(yy)*(a < fract(seed*.0625) ? .6 : 1.);\n" +
        "      float line = max(1.-step(px.x, abs(o.x)), 1.-step(px.y, abs(o.y)));\n" +
        "      line = max(line, max(1.-step(.004,abs(r-.30*min(1.,hw))), 1.-step(.004,abs(r-.38*min(1.,hw))))); t = mix(t, vec3(.95), line); }\n" +
        "    c = mix(c, t, samt); }\n" +
        // kompresi HP jadul: warna per blok, bocor mendatar, tingkat warna sedikit
        "  if(is(28.)){ if(k0.y>0.){ vec2 b = px*k0.y; vec3 m = src((floor(q/b)+.5)*b); c = mix(c, vec3(Lm(c)) + (m - Lm(m)), k0.w*samt); }\n" +
        "    if(k0.z>0.){ vec3 a = src(q + vec2(k0.z,0.)); c.r += (a.r - Lm(a))*.45*samt; }\n" +
        "    if(k0.x>0.) c = mix(c, floor(c*k0.x + by2(uv/px))/k0.x, samt); }\n" +
        // cat air: ambil kuadran paling rata (Kuwahara ringan); k0.y = hanya bagian gelap
        "  if(is(29.)){ vec3 base = src(q), best = base; float low = 9.;\n" +
        "    for(int n=0;n<4;n++){ vec2 sg = vec2(mod(float(n),2.)<.5 ? -1. : 1., n<2 ? -1. : 1.) * px * 2.2;\n" +
        "      vec3 a = src(q+sg*vec2(1.,.4)), d = src(q+sg*1.4);\n" +
        "      vec3 b = lite>.5 ? a : src(q+sg*vec2(.4,1.)), e = lite>.5 ? d : src(q+sg*.5);\n" +
        "      vec3 m = (a+b+d+e)*.25; float v = distance(a,m)+distance(b,m)+distance(d,m)+distance(e,m);\n" +
        "      if(v<low){ low = v; best = m; } }\n" +
        "    float wt = mix(1., 1.-smoothstep(.25,.65,Lm(base)), k0.y);\n" +
        "    c += (best - base)*wt*k0.x*samt; }\n" +
        // bokeh kamera ganda awal: tepi potongan subjek bergerigi dan meleset
        "  if(is(30.)){ vec2 d = (uv - vec2(.5,.55))*vec2(2.1,1.45);\n" +
        "    float cut = length(d) + (vno(uv*vec2(14.,20.))-.5)*.42;\n" +
        "    float m = smoothstep(.80,.86,cut); c += (disc(q,13.) - src(q))*m*samt; }\n" +
        // HDR+: bayangan diangkat, kontras lokal keras sampai berhalo
        "  if(is(31.)){ float near = 0.;\n" +
        "    float hn = mix(8.,4.,lite);\n" +
        "    for(int i=0;i<8;i++){ if(float(i)<hn){ float a = float(i)*mix(.7854,1.5708,lite)+mix(0.,.7854,lite); near += Lm(src(q+vec2(cos(a),sin(a))*px*24.)); } }\n" +
        "    float diff = Lm(src(q)) - near/hn;\n" +
        "    c = mix(c, sqrt(clamp(c,0.,1.)), .55*(1.-clamp(Lm(c),0.,1.))*samt);\n" +
        "    c += diff*.75*samt;\n" +
        "    c *= 1. - smoothstep(.02,.2, c.b - c.r)*.22*samt; }\n" +
        // flare ungu lensa ponsel
        "  if(is(32.)){ vec2 d = (uv - vec2(.84,.12))*vec2(1.,hw); float r = length(d);\n" +
        "    float g = smoothstep(.62,0.,r)*.34 + (1.-smoothstep(.0,.035,abs(r-.36)))*.10\n" +
        "      + (1.-smoothstep(.04,.075,length((uv-vec2(.36,.64))*vec2(1.,hw))))*.11;\n" +
        "    c += vec3(.55,.18,.85)*g*k0.x*samt; }\n" +
        "  float dark = 1.15 - w*.8;\n" +
        "  float gn = rnd(cell);\n" +
        "  c += (gn-.5)*grain*dark;\n" +
        "  vec2 big = floor(uv/(px*2.5)); float bn = rnd(big+1.7);\n" +
        "  c += (vec3(bn, fract(bn*7.13), fract(bn*13.71))-.5)*chroma*dark;\n" +
        "  if(scan>0.) c *= 1. - scan*.14*step(.5, fract(uv.y*240.));\n" +
        "  c += band*.09*rnd(floor(uv/px)+3.);\n" +
        "  if(tape>0. && uv.y>.965) c += tape*.3*(rnd(vec2(floor(uv.x*90.), floor(uv.y*480.)))-.3);\n" +
        // debu dan goresan film
        "  if(dust>0.){\n" +
        "    vec2 gr = uv/(px*34.); vec2 id = floor(gr); float r = rnd(id+31.);\n" +
        "    if(r > .988){ vec2 d2 = fract(gr)-.5-(vec2(rnd(id+1.), rnd(id+2.))-.5)*.5; d2.x *= 1.+rnd(id+3.)*2.;\n" +
        "      c = mix(c, vec3(r>.995 ? .93 : .08), smoothstep(.2,.04,length(d2))*dust*.85); }\n" +
        "    for(int i=0;i<3;i++){ float fi = float(i);\n" +
        "      if(rnd(vec2(fi,8.)) > .5){ float x = rnd(vec2(fi*7.+1.,3.)) + .004*sin(uv.y*9.+fi*2.);\n" +
        "        c += smoothstep(px.x*1.1, 0., abs(uv.x-x))*dust*.32*(.5+.5*rnd(vec2(floor(uv.y*14.),fi))); } } }\n" +
        // film 8mm: kedip cahaya dan bingkai gerbang proyektor
        "  if(weave>0.){ c *= 1. + (rnd(vec2(13.,7.))-.5)*.16*weave;\n" +
        "    vec2 bb = vec2(.5, .5*hw) - .066; float dd = length(max(abs(uv-.5)*vec2(1.,hw) - bb, 0.)) - .05;\n" +
        "    c *= 1. - smoothstep(-.006,.006,dd)*weave; }\n" +
        "  if(night>0.){ float y = pow(max(dot(c, lum), .001), .6)*1.12;\n" +
        "    vec3 g = vec3(.12,1.,.24)*y + vec3(0.,.05,.01) + (rnd(cell+7.)-.5)*.2;\n" +
        "    g *= (1. - .8*smoothstep(.15,.42,dot(o,o))) * (1. - .14*step(.5, fract(uv.y*240.)));\n" +
        "    c = mix(c, g, night); }\n" +
        "  if(glitch>0.) c += (rnd(vec2(floor(uv.y*300.),7.))-.5)*.4*glitch*step(.72, rnd(vec2(floor(uv.y*30.),3.)));\n" +
        "  if(fisheye>0.) c *= 1. - smoothstep(.98,1.03,rad)*fisheye;\n" +
        "  if(is(14.) && hw>.43){ float vis = .4184/hw*.5; if(abs(uv.y-.5) > mix(.5, max(vis,.33), samt)) c = vec3(0.); }\n" +
        "  if(is(17.) && max(abs(o.x),abs(o.y)) > .455) c = vec3(.02);\n" +
        "  if(is(19.)){ float m = .052; float yw = uv.y*hw, yb = (1.-uv.y)*hw;\n" +
        "    if(uv.x<m || uv.x>1.-m || yw<m || yb < .165*clamp(hw*.75, .55, 1.)) c = vec3(.945,.935,.905) - (rnd(cell+9.)-.5)*.03; }\n" +
        "  vec4 s = texture2D(stamp, uv); c = c*(1.-s.a) + s.rgb;\n" +
        "  gl_FragColor = vec4(clamp(c,0.,1.),1.);\n" +
        "}\n";

    Gl(boolean oes) {
        this.oes = oes;
        String head = oes ? "#extension GL_OES_EGL_image_external : require\n" : "";
        String decl = oes ? "uniform samplerExternalOES tex;\n" : "uniform sampler2D tex;\n";
        String fetch = oes ? "texture2D(tex, (tm*vec4(c.x, 1.-c.y, 0., 1.)).xy).rgb" : "texture2D(tex, c).rgb";
        String body = FS_BODY.replace("FETCH", fetch).replace("precision highp float;", "precision highp float;\n" + decl);
        prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, compile(GLES20.GL_VERTEX_SHADER, VS));
        GLES20.glAttachShader(prog, compile(GLES20.GL_FRAGMENT_SHADER, head + body));
        GLES20.glLinkProgram(prog);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException(GLES20.glGetProgramInfoLog(prog));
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

    // lokasi uniform diselesaikan sekali: lookup nama tiap frame membebani thread GL
    private final java.util.HashMap<String, Integer> locs = new java.util.HashMap<String, Integer>();
    private int loc(String n) {
        Integer i = locs.get(n);
        if (i == null) { i = GLES20.glGetUniformLocation(prog, n); locs.put(n, i); }
        return i;
    }
    private static final float[] ZERO = new float[16];
    private int attrib = -2;
    private void f(String n, float v) { GLES20.glUniform1f(loc(n), v); }

    private static final String[] V = {"contrast","sat","bright","temp","tint","fade","grain","vig","aber","bloom","sharp","soft","scan","leak","mono"};
    // nama uniform untuk e[8] dan seterusnya (flashfx diurus terpisah)
    private static final String[] E = {"chroma","fringe","smear","barrel",null,"night","tape","halation","pixel","fisheye","dust","weave","poster","beauty"};

    void draw(int tex, int stampTex, float[] tm, float cx, float cy, boolean mirror, boolean flip,
              int w, int h, Preset p, float seed, boolean flash) {
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(prog);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, stampTex);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, zooTex);
        GLES20.glUniform1i(loc("zoo"), 2);
        f("zooOn", zooTex != 0 ? 1 : 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(oes ? OES : GLES20.GL_TEXTURE_2D, tex);
        GLES20.glUniform1i(loc("tex"), 0);
        GLES20.glUniform1i(loc("stamp"), 1);
        if (tm != null) GLES20.glUniformMatrix4fv(loc("tm"), 1, false, tm, 0);
        GLES20.glUniform2f(loc("crop"), cx, cy);
        GLES20.glUniform2f(loc("shift"), shiftX, shiftY);
        // ukuran butir grain mengikuti lebar 1080 supaya preview = hasil
        GLES20.glUniform2f(loc("px"), 1.4f / 1080f, 1.4f / 1080f * w / h);
        f("mirror", mirror ? 1 : 0);
        f("flip", flip ? -1 : 1);
        f("seed", seed);
        f("rot", rot);
        f("glitch", glitch);
        f("lite", lite);
        f("edgeFix", edgeFix);
        f("style", p.style);
        f("samt", p.amt);
        float[] k = p.style >= 20 ? p.fx : ZERO;
        for (int i = 0; i < 3; i++) GLES20.glUniform4f(loc("k" + i), k[i * 4], k[i * 4 + 1], k[i * 4 + 2], k[i * 4 + 3]);
        f("protect", p.lofi == 0 && p.style == 0 && p.v[14] < .5f && p.e[Preset.NIGHT] == 0 ? 1 : 0);
        for (int i = 0; i < V.length; i++) f(V[i], p.v[i]);
        float[] e = p.e;
        f("curve", e[0]); f("gain", e[1]);
        GLES20.glUniform3f(loc("shadow"), e[2], e[3], e[4]);
        GLES20.glUniform3f(loc("light"), e[5], e[6], e[7]);
        for (int i = 0; i < E.length; i++) if (E[i] != null) f(E[i], e[8 + i]);
        f("flashfx", flash ? Math.max(e[12], .45f) : e[12]);
        float protect = p.lofi == 0 && p.style == 0 && p.v[14] < .5f && p.e[Preset.NIGHT] == 0 ? 1 : 0;
        f("needBlur", protect > 0 || p.v[10] != 0 || p.v[11] != 0 || e[9] != 0 || p.style == 3 || p.style == 25 ? 1 : 0);
        if (attrib == -2) attrib = GLES20.glGetAttribLocation(prog, "p");
        int a = attrib;
        GLES20.glEnableVertexAttribArray(a);
        GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, QUAD);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    static int texture(int target) {
        int[] t = new int[1];
        GLES20.glGenTextures(1, t, 0);
        GLES20.glBindTexture(target, t[0]);
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        return t[0];
    }
}
