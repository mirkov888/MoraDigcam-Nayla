package com.mora.digcam;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Lapisan alat virtual: sinyal, lensa, flash, film, gerak support, alat bantu monitor. */
final class RigFx {
    /** Nilai yang dikirim ke shader; dibuat ulang setiap ada perubahan, tidak diubah setelahnya. */
    static final class Params {
        float noise, bleed, sat = 1, warm, soft, hum, tear, drop;
        boolean noSignal;
        final float[] lens = new float[4];   // jenis1, param1, jenis2, param2
        final float[] amount = {1, 1};
        float flashType, flashPower, bpm = 120;
        final float[] flashColor = {1, 1, 1};
        boolean strobeSafe = true;
        final float[] film = {1, 1, 0, 0, 0, 0, 0, 0};
        float scan;
        float sway, slide, roll;
        final float[] assist = new float[4];   // false color, zebra, peaking, LUT (hanya preview)

        boolean same() {
            return !noSignal && noise == 0 && bleed == 0 && sat == 1 && warm == 0 && soft == 0 && hum == 0 && tear == 0 && lens[0] == 0 && lens[2] == 0
                    && flashType == 0 && film[0] == 1 && film[1] == 1 && film[2] == 0 && film[3] == 0 && film[4] == 0 && film[5] == 0 && film[6] == 0 && film[7] == 0
                    && scan == 0 && sway == 0 && slide == 0 && roll == 0 && assist[0] + assist[1] + assist[2] + assist[3] == 0;
        }
    }

    private static final String VS = "attribute vec2 p; varying vec2 uv; void main(){ uv = p*.5+.5; gl_Position = vec4(p,0.,1.); }";

    static final String FS =
        "precision highp float; varying vec2 uv; uniform sampler2D tex;\n" +
        "uniform vec4 sig, sig2, lens, flash, fa, fb, mov, mon; uniform vec3 fcol; uniform vec2 amt, px; uniform float time, scan, edgeFix;\n" +
        "float rnd(vec2 q){ return fract(sin(dot(q, vec2(12.9898,78.233)))*43758.5453); }\n" +
        "vec3 s(vec2 q){ return texture2D(tex, edgeFix>.5 ? 1.-abs(1.-mod(q,2.)) : clamp(q,0.,1.)).rgb; }\n" +
        "float Y(vec3 v){ return dot(v, vec3(.299,.587,.114)); }\n" +
        "vec3 blur(vec2 q, float r){ vec3 v = s(q); v += s(q+vec2(r,r*.5)) + s(q+vec2(-r,-r*.5)) + s(q+vec2(-r*.5,r)) + s(q+vec2(r*.5,-r)); return v/5.; }\n" +
        /* ubah koordinat menurut lensa */
        "vec2 warp(vec2 q, float k, float p, float a){ vec2 c = q-.5; float r = length(c);\n" +
        "  if(k<.5) return q;\n" +
        "  if(k<1.5) return .5 + c*mix(1., .52 + r*r*1.9, a*p);\n" +
        "  if(k<2.5) return .5 + c/mix(1., p, a);\n" +
        "  if(k<3.5) return .5 + c*vec2(1., mix(1., 1.+.18*p, a));\n" +
        "  if(k>4.5 && k<5.5){ float an = atan(c.y,c.x); float seg = 1.0472; an = abs(mod(an, seg) - seg*.5); return mix(q, .5 + r*vec2(cos(an), sin(an)), a); }\n" +
        "  if(k>19.5) return .5 + c*(1. - .12*a*(1.-r*2.)) + vec2(sin(q.y*18.+time*2.), cos(q.x*16.+time*1.7))*.006*a;\n" +
        "  return q; }\n" +
        /* ubah warna menurut lensa */
        "vec3 glass(vec3 v, vec2 q, float k, float p, float a){ vec2 c = uv-.5; float r = length(c);\n" +
        "  if(k<.5) return v;\n" +
        "  if(k<1.5) v *= 1. - a*smoothstep(mix(.62,.5,p-.5), mix(.7,.56,p-.5), r);\n" +
        "  else if(k<2.5) v *= 1. - .35*a*r*r*max(0., p-1.2);\n" +
        "  else if(k<3.5){ float f = 0.; for(int i=-6;i<=6;i++){ vec3 h = s(q+vec2(float(i)*.025*p, 0.)); f += max(Y(h)-.82, 0.)*(1.-abs(float(i))/7.); }\n" +
        "    v += vec3(.25,.5,1.)*f*.7*a; v *= 1. - step(.5-.06*p, abs(c.y))*a; }\n" +
        "  else if(k<4.5) v = mix(v, vec3(s(q+vec2(.09,.0)).r, v.g, s(q-vec2(.09,-.04)).b)*.5 + .5*(v + s(vec2(1.-q.x, q.y))*.45), a*.8);\n" +
        "  else if(k<5.5) v *= 1. - .3*a*r*r;\n" +
        "  else if(k<6.5){ vec3 b = blur(q, .012); v = mix(v, b, a*(1.-smoothstep(.02,.1,abs(c.x-.0)))); }\n" +
        "  else if(k<7.5){ float e = p>.5 ? smoothstep(.12,.4,r) : smoothstep(.1,.35,abs(c.y)); v = mix(v, blur(q, .014), e*a); v = mix(vec3(Y(v)), v, 1.+.3*a); }\n" +
        "  else if(k<8.5){ vec3 b = v; for(int i=1;i<=6;i++){ float an = float(i)*.035*smoothstep(.08,.45,r); b += s(.5 + mat2(cos(an),sin(an),-sin(an),cos(an))*(q-.5)); } v = mix(v, b/7., a); }\n" +
        "  else if(k<9.5){ v = mix(v, blur(q,.007), a); v *= 1. - a*smoothstep(.2,.58,r); }\n" +
        "  else if(k<10.5){ v = mix(v, blur(q,.011), a*smoothstep(.18,.5,r)); v = mix(v, vec3(s(q+c*.02).r, v.g, s(q-c*.02).b), a*p); v *= 1. - .7*a*p*r*r; }\n" +
        "  else if(k<11.5) v *= 1. - a*smoothstep(.36, .4, length(c*vec2(1.,px.x/px.y))*(.8+.3*p));\n" +
        "  else if(k<12.5){ float y = pow(Y(v), .55); v = mix(v, vec3(.1,1.,.25)*y + (rnd(uv*731.+fract(time))-.5)*.18, a); v *= 1.-a*smoothstep(.35,.55,r); }\n" +
        "  else if(k<13.5){ float y = dot(v, vec3(.5,.85,-.35)); v = mix(v, vec3(pow(clamp(y,0.,1.), .8)), a); }\n" +
        "  else if(k<14.5) v = mix(v, (v-.5)*1.06+.5 + vec3(-.015,0.,.015), a);\n" +
        "  else if(k<15.5){ float sky = smoothstep(0.,.2,v.b - v.r); v = mix(v, mix(vec3(Y(v)), v, 1.3)*(1.-.3*sky), a); }\n" +
        "  else if(k<16.5) v *= 1. - .6*a;\n" +
        "  else if(k<17.5){ vec3 g = blur(q,.022); v += max(g-.55, 0.)*1.3*a; v = mix(v, v*.93+.035, a); }\n" +
        "  else if(k<18.5){ float f = 0.; for(int i=1;i<=8;i++){ float o = float(i)*.012; float w = 1.-float(i)/9.;\n" +
        "      f += (max(Y(s(q+vec2(o,o)))-.85,0.)+max(Y(s(q-vec2(o,o)))-.85,0.)+max(Y(s(q+vec2(o,-o)))-.85,0.)+max(Y(s(q-vec2(o,-o)))-.85,0.))*w; }\n" +
        "    v += f*.75*a; }\n" +
        "  else if(k<19.5) v = mix(v, blur(q,.009)*1.04+.02, a*.75);\n" +
        "  else v = mix(v, v*vec3(.55,.95,1.1) + vec3(0.,.03,.06), a);\n" +
        "  return v; }\n" +
        "void main(){\n" +
        "  float t = floor(time*15.);\n" +
        "  if(sig2.w>.5){ float n = rnd(floor(uv/(px*2.)) + fract(time*7.)*53.); float bar = step(.85, fract(uv.y*2. - time*.7));\n" +
        "    gl_FragColor = vec4(vec3(n*.45 + bar*.12), 1.); return; }\n" +
        "  vec2 q = uv;\n" +
        "  if(mov.x+mov.y+mov.z>0.){ q = .5 + (q-.5)*(1. - 2.*(mov.x*2. + mov.y + mov.z));\n" +
        "    q += vec2(sin(time*7.3)+sin(time*3.1), sin(time*8.9+1.)+sin(time*2.3))*.5*mov.x; q.x += sin(time*.55)*mov.y;\n" +
        "    float an = sin(time*1.9)*mov.z; q = .5 + mat2(cos(an),sin(an),-sin(an),cos(an))*(q-.5); }\n" +
        "  q = warp(q, lens.x, lens.y, amt.x); q = warp(q, lens.z, lens.w, amt.y);\n" +
        "  if(sig2.z>0.){ float row = floor(uv.y*90.); q.x += step(1.-sig2.z*.25, rnd(vec2(row, t)))*(rnd(vec2(t, row))-.5)*.12; }\n" +
        "  vec3 v = s(q);\n" +
        "  if(sig2.x>0.) v = mix(v, blur(q, .004), sig2.x);\n" +
        "  if(sig.y>0.){ float d = .012*sig.y; vec3 c2 = vec3(s(q+vec2(d,0.)).r, s(q).g, s(q-vec2(d*.6,0.)).b); v = vec3(Y(v)) + mix(v-Y(v), c2-Y(c2), min(1.,sig.y*1.4)); }\n" +
        "  v = glass(v, q, lens.x, lens.y, amt.x); v = glass(v, q, lens.z, lens.w, amt.y);\n" +
        "  if(abs(lens.x-1.)<.1 || abs(lens.z-1.)<.1) v *= step(max(abs(q.x-.5),abs(q.y-.5)), .5);\n" +
        /* flash */
        "  float ft = flash.x, pw = flash.y;\n" +
        "  if(ft>.5){ vec2 c = uv-.5; float r = length(c); float y0 = Y(v);\n" +
        "    float fall = ft<1.5 ? exp(-r*r*5.) : ft<2.5 ? .55+.45*exp(-r*r*3.) : ft<3.5 ? smoothstep(.06,.2,r)*exp(-r*r*4.)*1.4 : ft<4.5 ? .8 : ft<5.5 ? exp(-r*r*2.)*.8 : .7;\n" +
        "    if(ft>5.5 && ft<6.5) v = mix(v, vec3(.55,1.,.65)*pow(y0*(1.+2.6*pw*exp(-r*r*3.)), .75), pw*.9);\n" +
        "    else if(ft>6.5 && ft<7.5) v = mix(v, v*fcol*.9 + fcol*pow(max(v.g,v.b),3.)*1.2, pw);\n" +
        "    else if(ft>7.5 && ft<8.5) v += fcol*pw*.55*max(0.,1.-uv.x*1.7) + vec3(.1,.8,1.)*pw*.45*max(0.,uv.x*1.7-.7);\n" +
        "    else if(ft>8.5 && ft<9.5){ vec2 g = abs(fract((uv + vec2(y0*.05, time*.05))*11.)-.5); v += fcol*pw*step(.465, max(g.x,g.y)); }\n" +
        "    else { float on = 1.; if(ft>9.5) on = step(.5, fract(time*flash.z)); v *= 1. + fcol*pw*fall*.9*on; v += fcol*pw*fall*.05*on; if(ft<1.5) v *= 1.-.45*pw*smoothstep(.25,.7,r); } }\n" +
        /* film */
        "  float y = Y(v);\n" +
        "  if(fa.x!=1. || fa.y!=1. || fa.z!=0. || fa.w!=0.){ v = mix(vec3(y), v, fa.x); v = (v-.5)*fa.y + .5; v += vec3(fa.z*.5, fa.w*-.4, -fa.z*.5); }\n" +
        "  if(fb.y>0.){ float h = 0.; for(int i=0;i<8;i++){ float an = float(i)*.785; h += max(Y(s(q+vec2(cos(an),sin(an))*.018))-.8, 0.); } v += vec3(.9,.2,.05)*h*.5*fb.y; }\n" +
        "  if(fb.z>.5) v = vec3(Y(v));\n" +
        "  if(fb.w>.5){ float leaf = smoothstep(.0,.15, v.g - max(v.r, v.b)*.9); v = mix(v, vec3(v.g*.85, v.b*.6, v.g*.95), leaf); }\n" +
        "  if(fb.x>0.) v += (rnd(floor(uv/(px*1.5)) + fract(time*11.)*71.)-.5)*fb.x*.6*(1.-y*.5);\n" +
        "  if(scan>.5 && scan<1.5){ v = v*.93+.035; v += (rnd(floor(uv*600.))-.5)*.02; float d = step(.9985, rnd(floor(uv*240.))); v = mix(v, vec3(.1), d); }\n" +
        "  if(scan>1.5){ v = mix(v, vec3(1.), .28*exp(-pow((uv.x*.8+uv.y*.6-.45)*5.,2.))); v *= 1.-.25*length(uv-.5); }\n" +
        /* sinyal */
        "  v = mix(vec3(Y(v)), v, sig.z); v += vec3(sig.w*.5, 0., -sig.w*.5);\n" +
        "  if(sig.x>0.){ vec2 g = floor(uv/(px*1.5)); v += (rnd(g + fract(time*13.)*91.)-.5)*sig.x*.55; v.rb += (rnd(g.yx*.5 + t)-.5)*sig.x*.18; }\n" +
        "  if(sig2.y>0.) v += sin(uv.y*28. - time*9.)*.045*sig2.y;\n" +
        "  v = clamp(v,0.,1.);\n" +
        /* alat bantu monitor, hanya preview */
        "  if(mon.w>.5) v = clamp((v-.5)*1.22+.5, 0., 1.)*vec3(1.04,1.,.97);\n" +
        "  if(mon.x>.5){ float l = Y(v); v = l<.04 ? vec3(.5,0.,.8) : l<.15 ? vec3(0.,.2,1.) : l<.38 ? vec3(l) : l<.48 ? vec3(0.,.8,.2) : l<.55 ? vec3(l) : l<.68 ? vec3(1.,.55,.6) : l<.86 ? vec3(l) : l<.96 ? vec3(1.,.9,0.) : vec3(1.,0.,0.); }\n" +
        "  if(mon.y>.5 && Y(v)>.9) v = mix(v, vec3(0.), step(.5, fract((uv.x+uv.y)*60. + time*2.)));\n" +
        "  if(mon.z>.5){ float e = abs(Y(s(q+vec2(px.x,0.)))-Y(s(q-vec2(px.x,0.)))) + abs(Y(s(q+vec2(0.,px.y)))-Y(s(q-vec2(0.,px.y)))); v = mix(v, vec3(1.,.1,.1), step(.16, e)); }\n" +
        "  gl_FragColor = vec4(v, 1.);\n" +
        "}\n";

    /** 1 = sample keluar tepi dicerminkan (anti streak); 0 = clamp lama, khusus Hi8. */
    float edgeFix = 1;
    private final FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private int prog;

    RigFx() { quad.put(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}).position(0); }

    private final java.util.HashMap<String, Integer> locs = new java.util.HashMap<String, Integer>();
    private int attrib = -2;
    private int u(String n) {
        Integer i = locs.get(n);
        if (i == null) { i = GLES20.glGetUniformLocation(prog, n); locs.put(n, i); }
        return i;
    }

    /** monitor = sertakan alat bantu yang hanya tampil di layar. vw/vh = ukuran virtual pola. */
    void draw(int tex, Params p, float time, int w, int h, int vw, int vh, boolean monitor) {
        if (prog == 0) {
            prog = GLES20.glCreateProgram();
            int[] ok = new int[1];
            String[] src = {VS, FS};
            int[] type = {GLES20.GL_VERTEX_SHADER, GLES20.GL_FRAGMENT_SHADER};
            for (int i = 0; i < 2; i++) {
                int id = GLES20.glCreateShader(type[i]);
                GLES20.glShaderSource(id, src[i]);
                GLES20.glCompileShader(id);
                GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0);
                if (ok[0] == 0) throw new RuntimeException(GLES20.glGetShaderInfoLog(id));
                GLES20.glAttachShader(prog, id);
            }
            GLES20.glLinkProgram(prog);
        }
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(prog);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        GLES20.glUniform1i(u("tex"), 0);
        GLES20.glUniform4f(u("sig"), p.noise, p.bleed, p.sat, p.warm);
        GLES20.glUniform4f(u("sig2"), p.soft, p.hum, p.tear, p.noSignal ? 1 : 0);
        GLES20.glUniform4f(u("lens"), p.lens[0], p.lens[1], p.lens[2], p.lens[3]);
        GLES20.glUniform2f(u("amt"), p.amount[0], p.amount[1]);
        // strobo dibatasi 3 kedip per detik selama peringatan aman menyala
        float hz = p.bpm / 60f;
        GLES20.glUniform4f(u("flash"), p.flashType, p.flashPower, p.strobeSafe ? Math.min(3, hz) : hz, 0);
        GLES20.glUniform3f(u("fcol"), p.flashColor[0], p.flashColor[1], p.flashColor[2]);
        GLES20.glUniform4f(u("fa"), p.film[0], p.film[1], p.film[2], p.film[3]);
        GLES20.glUniform4f(u("fb"), p.film[4], p.film[5], p.film[6], p.film[7]);
        GLES20.glUniform1f(u("scan"), p.scan);
        GLES20.glUniform1f(u("edgeFix"), edgeFix);
        GLES20.glUniform4f(u("mov"), p.sway, p.slide, p.roll, 0);
        GLES20.glUniform4f(u("mon"), monitor ? p.assist[0] : 0, monitor ? p.assist[1] : 0, monitor ? p.assist[2] : 0, monitor ? p.assist[3] : 0);
        GLES20.glUniform1f(u("time"), time);
        GLES20.glUniform2f(u("px"), 1f / vw, 1f / vh);
        if (attrib == -2) attrib = GLES20.glGetAttribLocation(prog, "p");
        int a = attrib;
        GLES20.glEnableVertexAttribArray(a);
        GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 0, quad);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }
}
