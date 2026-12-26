package com.mora.digcam;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Lapisan efek BEND ADVANCE di atas hasil bend, plus penempelan tulisan OSD sesudahnya. */
final class LabFx {
    private static final String VS =
        "attribute vec2 p; varying vec2 uv;" +
        "void main(){ uv = p*.5+.5; gl_Position = vec4(p,0.,1.); }";

    /** kind -1 = INPUT (GARIS, WARNA, EDGE, ZOOM, RGB), 0..6 = blok sesuai BendLab.BLOCKS. */
    static final String FS =
        "precision highp float; varying vec2 uv;\n" +
        "uniform sampler2D tex, prev, dr, dg, db; uniform vec4 a, b, g, m; uniform float kind, amt, chan, time; uniform vec2 px;\n" +
        "float rnd(vec2 q){ return fract(sin(dot(q, vec2(12.9898,78.233)))*43758.5453); }\n" +
        "vec2 mir(vec2 q){ return 1.-abs(1.-mod(q,2.)); }\n" +
        "vec3 s(vec2 q){ return texture2D(tex, mir(q)).rgb; }\n" +
        "float efade(vec2 q){ return smoothstep(0.,.06,min(min(q.x,1.-q.x),min(q.y,1.-q.y))); }\n" +
        "float Y(vec3 v){ return dot(v, vec3(.299,.587,.114)); }\n" +
        "void main(){\n" +
        "  float t = floor(time*12.); vec2 q = uv; vec3 o = s(uv), v = o;\n" +
        "  if(kind<-.5){ float garis=a.x, warna=a.y, edge=a.z, zoom=a.w, rgb=b.x;\n" +
        "    if(zoom>0.){ float band = floor(uv.y*6.); float r = rnd(vec2(band, t));\n" +
        "      if(r < .25+zoom*.7) q = (q-.5)/(1.+zoom*(.25+r)) + .5 + vec2((rnd(vec2(t,band))-.5)*.05*zoom, 0.); }\n" +
        "    if(garis>0.){ float row = floor(uv.y*48.); q.x += step(.55, rnd(vec2(row, t)))*(rnd(vec2(t, row))-.5)*.2*garis; }\n" +
        "    float d = rgb*.06;\n" +
        "    v = vec3(s(q+vec2(d,0.)).r, s(q).g, s(q-vec2(d, d*.35)).b);\n" +
        "    if(edge>0.){ float e = abs(Y(s(q+vec2(px.x*2.,0.)))-Y(s(q-vec2(px.x*2.,0.)))) + abs(Y(s(q+vec2(0.,px.y*2.)))-Y(s(q-vec2(0.,px.y*2.))));\n" +
        "      vec2 g = floor(uv/(px*3.));\n" +
        "      float hit = smoothstep(.04,.2,e)*step(rnd(g+t), .35+edge*.65);\n" +
        "      vec3 scat = s(q + (vec2(rnd(g+t+3.), rnd(g+t+9.))-.5)*.16*edge);\n" +
        "      v = mix(v, scat.gbr*1.25, clamp(hit*edge*2., 0., 1.)); }\n" +
        "    if(warna>0.){ float an = warna*5.6; vec3 k = vec3(.57735); float cs = cos(an);\n" +
        "      vec3 rot = v*cs + cross(k, v)*sin(an) + k*dot(k, v)*(1.-cs);\n" +
        "      v = clamp((rot - Y(rot))*(1.+warna) + Y(rot), 0., 1.); }\n" +
        "  } else if(kind<.5){ vec3 ir = .5+.5*cos(6.2832*(Y(o)*1.6 + vec3(.0,.33,.67) + .15));\n" +
        "    v = mix(o, ir*(.25+.95*Y(o)), min(1., amt*1.15));\n" +
        "  } else if(kind<1.5){ float right = step(amt, uv.x);\n" +
        "    q += right*vec2(.045, .085); q = mix(q, fract(q), right); v = s(q);\n" +
        "    v = mix(v, v.brg, .55*right);\n" +
        "    v += vec3(1.,.9,.95)*(1.-smoothstep(0., px.x*2.5, abs(uv.x-amt)))*step(amt,.995)*.8;\n" +
        "  } else if(kind<2.5){ float col = floor(uv.x/(px.x*3.)); float len = max(rnd(vec2(col, 7.))-.2, 0.)*.6*amt;\n" +
        "    q.y -= len*smoothstep(.12,.6, Y(s(q-vec2(0.,len)))); v = s(q);\n" +
        "  } else if(kind<3.5){ float y0 = Y(o); q.y -= (y0*.22 - .04 + sin(q.x*27.+time*2.)*.025)*amt; q.x += sin(q.y*19.+y0*8.)*.04*amt; v = s(q);\n" +
        "  } else if(kind<4.5){ float lv = floor(mix(9., 2., amt)+.5); v = mix(o, floor(o*lv+.5)/lv, min(1., amt*4.));\n" +
        "  } else if(kind<5.5){ vec2 g = floor(uv/(px*2.)); float n = rnd(g + fract(time*7.)*91.);\n" +
        "    v = mix(o, vec3(n), amt*amt*.75); v += (n-.5)*.35*amt;\n" +
        "    float row = floor(uv.y/(px.y*2.)); v += step(1.-.05*amt, rnd(vec2(row, t)))*step(.5, rnd(g+t))*.8;\n" +
        "  } else if(kind>9.5){ v = vec3(texture2D(dr,uv).r, texture2D(dg,uv).g, texture2D(db,uv).b);\n" +
        "  } else if(kind>8.5){\n" +   // geometri: g = crt, barrel, gelombang v, gelombang h; m.x rolling
        "    vec2 c2 = uv-.5; float r2 = dot(c2,c2); q = .5 + c2*(1. + g.y*.9*r2 + g.x*.35*r2) / (1. + g.y*.22 + g.x*.08);\n" +
        "    q.x += c2.y*g.x*.0 + sin(q.y*26. + time*4.)*.035*g.w; q.y += sin(q.x*22. + time*3.)*.035*g.z;\n" +
        "    q.x += (q.y-.5)*m.x*.28*sin(time*1.7+1.);\n" +
        "    v = s(q); float out_ = step(.5, max(abs(q.x-.5), abs(q.y-.5)));\n" +
        "    v *= 1. - g.x*.45*step(.5, fract(uv.y/(px.y*3.))); v *= 1. - g.x*1.1*r2; v *= 1.-out_;\n" +
        "  } else if(kind>7.5){\n" +   // datamosh: m.x bloom, m.y melt
        "    float yc = Y(o), yp = Y(texture2D(dr,uv).rgb);\n" +
        "    vec2 gr = vec2(Y(s(uv+vec2(px.x*3.,0.)))-Y(s(uv-vec2(px.x*3.,0.))), Y(s(uv+vec2(0.,px.y*3.)))-Y(s(uv-vec2(0.,px.y*3.))));\n" +
        "    vec2 blk = floor(uv/(px*8.)); vec2 flow = gr*(yc-yp)*(.35+m.x*1.6) + (vec2(rnd(blk+t), rnd(blk+t+5.))-.5)*.006*m.x;\n" +
        "    flow.y += m.y*.006*(.3+yc);\n" +
        "    vec3 old = mix(o, texture2D(prev, mir(uv - flow)).rgb, efade(uv));\n" +
        "    float fresh = (1.-amt)*(1.-amt)*.6 + (1.-amt)*.04 + .004;\n" +
        "    v = mix(old, o, fresh);\n" +
        "  } else if(kind>6.5){\n" +   // pixel sort: m.z ambang, m.w arah, b.x gelap
        "    vec2 dir = m.w<.5 ? vec2(0.,1.) : m.w<1.5 ? vec2(0.,-1.) : m.w<2.5 ? vec2(1.,0.) : vec2(-1.,0.);\n" +
        "    float limit = m.z, run = 1.; float best = b.x>.5 ? 1.-Y(o) : Y(o);\n" +
        "    float me = step(limit, best); vec2 step_ = dir*amt*.3/24.;\n" +
        "    for(int i=1;i<=24;i++){ vec2 qq = uv + step_*float(i); vec3 c3 = s(qq); float key = b.x>.5 ? 1.-Y(c3) : Y(c3);\n" +
        "      run *= step(limit, key) * step(0.,qq.x) * step(qq.x,1.) * step(0.,qq.y) * step(qq.y,1.); if(me*run>0. && key>best){ best = key; v = c3; } }\n" +
        "  } else {\n" +   // feedback: b.y zoom, b.z putar, b.w decay
        "    vec2 m = (uv-.5)/(1.+.1*b.y*amt); float an = .1*b.z*amt; m = mat2(cos(an), sin(an), -sin(an), cos(an))*m + .5;\n" +
        "    vec3 old = mix(o, texture2D(prev, mir(m)).rgb, efade(uv))*(.995 - b.w*.14);\n" +
        "    v = mix(o, old, min(amt,1.)*.92); }\n" +
        "  v = clamp(v,0.,1.);\n" +
        "  if(chan>.5){\n" +
        "    if(chan<1.5) v = vec3(v.r, o.g, o.b); else if(chan<2.5) v = vec3(o.r, v.g, o.b);\n" +
        "    else if(chan<3.5) v = vec3(o.r, o.g, v.b); else v = clamp(o + (Y(v)-Y(o)), 0., 1.); }\n" +
        "  gl_FragColor = vec4(v, 1.);\n" +
        "}\n";

    private static final String OVER =
        "precision highp float; varying vec2 uv; uniform sampler2D tex, stamp;\n" +
        "void main(){ vec3 v = texture2D(tex, uv).rgb; vec4 st = texture2D(stamp, uv); gl_FragColor = vec4(v*(1.-st.a)+st.rgb, 1.); }\n";

    private final FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private int fx, over;

    LabFx() {
        quad.put(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
    }

    private static int link(String f) {
        int prog = GLES20.glCreateProgram();
        String[] src = {VS, f};
        int[] type = {GLES20.GL_VERTEX_SHADER, GLES20.GL_FRAGMENT_SHADER};
        int[] ok = new int[1];
        for (int i = 0; i < 2; i++) {
            int id = GLES20.glCreateShader(type[i]);
            GLES20.glShaderSource(id, src[i]);
            GLES20.glCompileShader(id);
            GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0);
            if (ok[0] == 0) throw new RuntimeException(GLES20.glGetShaderInfoLog(id));
            GLES20.glAttachShader(prog, id);
        }
        GLES20.glLinkProgram(prog);
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException(GLES20.glGetProgramInfoLog(prog));
        return prog;
    }

    private final java.util.HashMap<String, Integer> locs = new java.util.HashMap<String, Integer>();
    private int loc(int prog, String n) {
        String k = prog + ":" + n;
        Integer i = locs.get(k);
        if (i == null) { i = GLES20.glGetUniformLocation(prog, n); locs.put(k, i); }
        return i;
    }
    private void bind(int prog, String name, int unit, int tex) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        GLES20.glUniform1i(loc(prog, name), unit);
    }

    private int attribFx = -2, attribOver = -2;
    private void quad(int prog) {
        int p = prog == fx ? (attribFx == -2 ? attribFx = GLES20.glGetAttribLocation(prog, "p") : attribFx)
                : (attribOver == -2 ? attribOver = GLES20.glGetAttribLocation(prog, "p") : attribOver);
        GLES20.glEnableVertexAttribArray(p);
        GLES20.glVertexAttribPointer(p, 2, GLES20.GL_FLOAT, false, 0, quad);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    private int two(int w, int h, int[] fb, int i) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fb[i * 2]);
        return fb[i * 2 + 1];
    }

    private void pass(int tex, int prev, float kind, float amt, int chan) {
        GLES20.glUniform1f(loc(fx, "kind"), kind);
        GLES20.glUniform1f(loc(fx, "amt"), amt);
        GLES20.glUniform1f(loc(fx, "chan"), chan);
        bind(fx, "prev", 1, prev);
        bind(fx, "tex", 0, tex);
        quad(fx);
    }

    /**
     * Jalankan INPUT lalu rantai blok, bolak-balik di ping {fbA, texA, fbB, texB}.
     * v = nilai tujuan matriks, d = kedalaman tiap blok. Mengembalikan tekstur hasil.
     */
    int run(int tex, int hold, int[] ping, BendLab.Block[] chain, float[] v, float[] d, BendLab l,
            float time, int w, int h, int vw, int vh) {
        if (fx == 0) fx = link(FS);
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(fx);
        GLES20.glUniform1f(loc(fx, "time"), time);
        GLES20.glUniform2f(loc(fx, "px"), 1f / vw, 1f / vh);
        GLES20.glUniform4f(loc(fx, "a"), v[0], v[1], v[8], v[10]);
        GLES20.glUniform4f(loc(fx, "b"), v[11], l.fbZoom, l.fbRotate, l.fbDecay);
        boolean solo = false;
        for (BendLab.Block b : chain) if (b.on && b.solo) solo = true;
        int cur = tex, i = 0;
        if (!solo && v[0] + v[1] + v[8] + v[10] + v[11] > 0) {
            int next = two(w, h, ping, i);
            pass(cur, hold, -1, 0, 0);
            cur = next;
            i = 1 - i;
        }
        for (int n = 0; n < chain.length && n < d.length; n++) {
            BendLab.Block b = chain[n];
            if (!b.on || (solo && !b.solo) || d[n] <= 0) continue;
            int next = two(w, h, ping, i);
            pass(cur, hold, b.type, d[n], b.chan);
            cur = next;
            i = 1 - i;
        }
        return cur;
    }

    /** Efek lanjutan: kind 7 pixel sort, 8 datamosh, 9 geometri, 10 telat kanal. */
    void extra(int kind, float amt, float[] g, float[] m, float dark, float time, int tex, int prev, int dr, int dg, int db,
               int w, int h, int vw, int vh) {
        if (fx == 0) fx = link(FS);
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(fx);
        GLES20.glUniform1f(loc(fx, "time"), time);
        GLES20.glUniform2f(loc(fx, "px"), 1f / vw, 1f / vh);
        GLES20.glUniform4f(loc(fx, "g"), g[0], g[1], g[2], g[3]);
        GLES20.glUniform4f(loc(fx, "m"), m[0], m[1], m[2], m[3]);
        GLES20.glUniform4f(loc(fx, "b"), dark, 0, 0, 0);
        bind(fx, "dr", 2, dr);
        bind(fx, "dg", 3, dg);
        bind(fx, "db", 4, db);
        pass(tex, prev, kind, amt, 0);
    }

    void stamp(int tex, int stamp, int w, int h) {
        if (over == 0) over = link(OVER);
        GLES20.glViewport(0, 0, w, h);
        GLES20.glUseProgram(over);
        bind(over, "stamp", 1, stamp);
        bind(over, "tex", 0, tex);
        quad(over);
    }
}
