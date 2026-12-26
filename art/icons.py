"""10 icon pastel Mora Digcam (digambar sendiri) + 1 dari gambar kiriman pengguna."""
import cairosvg, io, os, sys
from PIL import Image, ImageFilter, ImageDraw
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main')
INK = '#3A3350'

def r(x, y, w, h, rx, f, sw=7, st=INK):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{f}" stroke="{st}" stroke-width="{sw}"/>'
def c(x, y, rad, f, sw=0, st=INK):
    return f'<circle cx="{x}" cy="{y}" r="{rad}" fill="{f}" stroke="{st}" stroke-width="{sw}"/>'
def path(d, f, sw=7, st=INK):
    return f'<path d="{d}" fill="{f}" stroke="{st}" stroke-width="{sw}" stroke-linejoin="round" stroke-linecap="round"/>'
def lens(x, y, rad, ring):
    return (c(x, y, rad, ring, 7) + c(x, y, rad * .72, '#4A4266') + c(x, y, rad * .46, '#2B2545')
            + c(x, y, rad * .24, '#7D8FE0') + c(x - rad * .26, y - rad * .28, rad * .14, '#FFFFFF'))

# semua digambar di kanvas 432; area aman kira-kira 100..332
ART = {
 'handycam': ('#FFE1EC', '#FFC2D9',
    r(112,160,170,120,34,'#BFE3FF') + r(150,132,100,34,14,'#FFF6E8') + lens(150,220,56,'#FFF6E8')
    + r(276,176,46,86,16,'#8FCBFA') + c(236,186,11,'#FF7FA8') + r(214,222,56,34,9,'#FFF6E8',6)),
 'shoulder': ('#E4F7EA', '#C4EBD3',
    path('M150 160 q0-42 46-42 h56 q30 0 30 30','none',16) + r(130,156,190,108,24,'#FFF4DC')
    + r(84,166,58,86,14,'#6E648F') + lens(108,209,38,'#B7A8E8') + r(198,184,92,52,12,'#FFC7A8') + c(220,210,12,'#FFF4DC',5)
    + c(266,210,12,'#FFF4DC',5) + r(316,176,28,40,9,'#6E648F')),
 'minidv': ('#E9E2FF', '#D3C6FA',
    r(96,138,240,156,22,'#FFD9E6') + r(116,156,200,76,12,'#FFF8EC') + r(136,170,160,48,24,'#6E648F')
    + c(164,194,19,'#FFF8EC',5) + c(268,194,19,'#FFF8EC',5) + r(198,182,36,24,4,'#B9DDF7',4)
    + path('M140 294 l14-44 h124 l14 44','#FFC3D8') + c(164,274,7,INK) + c(268,274,7,INK)),
 'vhs': ('#FFF0C9', '#FFDFA0',
    r(84,144,264,152,18,'#8E83B8') + r(108,164,216,56,8,'#FFF8EC') + path('M108 182 h216','none',10,'#FF9DB6')
    + path('M108 200 h216','none',10,'#9ADBC8') + r(140,232,152,46,23,'#CFC6EE') + c(168,255,17,'#FFF8EC',5)
    + c(264,255,17,'#FFF8EC',5)),
 'digicam': ('#DDF1FF', '#BBE0FB',
    r(150,128,62,30,10,'#FF9DB6') + r(92,150,248,148,30,'#FFC9DC') + path('M96 262 h240','none',7)
    + lens(236,222,60,'#FFF6E8') + r(112,170,56,30,9,'#FFF6E8',6) + c(130,232,12,'#FFE27A',5)),
 'instant': ('#FFE3D3', '#FFCBB0',
    r(166,228,100,104,6,'#FFFFFF',6) + r(178,240,76,64,2,'#9ADBC8',0) + r(110,118,212,150,36,'#FFF6E8')
    + lens(216,192,52,'#BFE3FF') + r(132,138,42,28,7,'#6E648F',5) + c(288,152,13,'#FF9DB6',5)
    + path('M132 232 h50','none',9,'#FF9DB6') + path('M132 248 h50','none',9,'#FFD76E')),
 'roll': ('#E2F6F4', '#C0EBE7',
    path('M232 176 h92 q14 0 14 14 v82 h-106 z','#7A6A8F') + ''.join(r(248+i*26,186,13,13,3,'#E2F6F4',0)+r(248+i*26,248,13,13,3,'#E2F6F4',0) for i in range(3))
    + r(112,140,128,160,22,'#FFE08A') + r(100,126,152,30,10,'#8E83B8') + r(100,286,152,30,10,'#8E83B8')
    + r(154,104,44,24,7,'#8E83B8') + r(112,190,128,58,0,'#FF9DB6',7) + c(176,219,17,'#FFF8EC',5)),
 'super8': ('#F6E3F7', '#E8C6EC',
    c(168,140,48,'#BFE3FF',7) + c(168,140,13,'#FFF8EC',5) + c(268,150,38,'#FFD9A0',7) + c(268,150,10,'#FFF8EC',5)
    + r(122,182,184,100,22,'#FFF4DC') + r(70,200,60,64,10,'#8E83B8') + lens(100,232,34,'#B9DDF7')
    + path('M222 282 l-16 58 h46 l12-58 z','#8E83B8') + c(266,214,13,'#FF9DB6',5) + r(170,228,70,30,8,'#9ADBC8',6)),
 'mcd': ('#FFF5F9', '#E7DCFF',
    r(108,120,216,196,44,'#CDEBD9') + r(134,146,164,108,14,'#FFF8EC') + r(146,158,140,84,8,'#AFC8F5',0)
    + path('M146 242 l46-46 30 28 26-22 38 40 z','#8FD0B4',0) + c(258,182,13,'#FFE27A') + c(160,286,16,'#FF9DB6',6)
    + r(214,276,72,20,10,'#FFF8EC',6) + r(186,100,60,26,10,'#FF9DB6')),
}

def png(svg, size=432):
    return Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode(), output_width=size, output_height=size))).convert('RGBA')

def wrap(body): return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 432 432">{body}</svg>'

def backdrop(a, b):
    g = (f'<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{a}"/>'
         f'<stop offset="1" stop-color="{b}"/></linearGradient></defs><rect width="432" height="432" fill="url(#g)"/>')
    g += ''.join(f'<rect x="{x}" y="{y}" width="14" height="14" fill="#FFFFFF" opacity="{o}"/>'
                 for x, y, o in [(96,100,.8),(114,118,.5),(314,110,.7),(332,128,.4),(92,300,.5),(316,306,.6)])
    return wrap(g)

def photo(path_in):
    src = Image.open(path_in).convert('RGB')
    side = 276
    # latar: warna tepi gambar diteruskan ke luar, lalu gambar penuh di tengah dengan tepi lembut
    bg = src.resize((side, side), Image.LANCZOS)
    big = Image.new('RGB', (432, 432))
    off = (432 - side) // 2
    big.paste(bg.resize((side, off), box=(0, 0, side, 6)), (off, 0))
    big.paste(bg.resize((side, off), box=(0, side - 6, side, side)), (off, off + side))
    big.paste(bg, (off, off))
    big.paste(big.crop((off, 0, off + 6, 432)).resize((off, 432)), (0, 0))
    big.paste(big.crop((off + side - 6, 0, off + side, 432)).resize((off, 432)), (off + side, 0))
    soft = big.filter(ImageFilter.GaussianBlur(9))
    mask = Image.new('L', (432, 432), 0)
    ImageDraw.Draw(mask).rectangle((off + 8, off + 8, off + side - 8, off + side - 8), fill=255)
    return Image.composite(big, soft, mask.filter(ImageFilter.GaussianBlur(5))).convert('RGBA')

def save(name, bg, fg):
    d = os.path.join(ROOT, 'res', 'drawable-xxxhdpi')
    os.makedirs(d, exist_ok=True)
    os.makedirs(os.path.join(ROOT, 'res', 'mipmap-anydpi-v26'), exist_ok=True)
    bg.save(os.path.join(d, f'icon_{name}_bg.png'), optimize=True)
    fg.save(os.path.join(d, f'icon_{name}_fg.png'), optimize=True)
    with open(os.path.join(ROOT, 'res', 'mipmap-anydpi-v26', f'icon_{name}.xml'), 'w') as f:
        f.write('<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                f'  <background android:drawable="@drawable/icon_{name}_bg"/>'
                f'<foreground android:drawable="@drawable/icon_{name}_fg"/>\n</adaptive-icon>\n')

NAMES = ['vhspop'] + list(ART)
sheet = []
clear = Image.new('RGBA', (432, 432), (0, 0, 0, 0))
p = photo(sys.argv[1]) if len(sys.argv) > 1 else None
if p: save('vhspop', p, clear); sheet.append(p)
for n, (a, b, body) in ART.items():
    bg, fg = png(backdrop(a, b)), png(wrap(f'<g transform="translate(216 216) scale(.9) translate(-216 -216)">{body}</g>'))
    save(n, bg, fg); sheet.append(Image.alpha_composite(bg, fg))
# pratinjau: potongan seperti di launcher
out = Image.new('RGB', (5 * 240, 2 * 240), (32, 30, 40))
m = Image.new('L', (288, 288), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, 287, 287), 92, fill=255)
for i, im in enumerate(sheet):
    cut = im.crop((72, 72, 360, 360))
    out.paste(cut.resize((216, 216)), ((i % 5) * 240 + 12, (i // 5) * 240 + 12), m.resize((216, 216)))
os.makedirs('/tmp/render', exist_ok=True)
out.save('/tmp/render/icons.png')
# Ikon utama dan VHS Pop dari SVG repo; VHS Pop foto pengguna tidak disimpan di repo.
for src, dst in [('bg.svg','ic_bg.png'), ('fg.svg','ic_fg.png')]:
    svg = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), src), 'rb').read()
    cairosvg.svg2png(bytestring=svg, write_to=os.path.join(ROOT, 'res', 'drawable-xxxhdpi', dst), output_width=432, output_height=432)
if not p:
    import shutil
    d = os.path.join(ROOT, 'res', 'drawable-xxxhdpi')
    shutil.copy(os.path.join(d, 'icon_digicam_bg.png'), os.path.join(d, 'icon_vhspop_bg.png'))
    shutil.copy(os.path.join(d, 'icon_digicam_fg.png'), os.path.join(d, 'icon_vhspop_fg.png'))
