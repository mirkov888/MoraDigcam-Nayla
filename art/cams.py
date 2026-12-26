"""Gambar 29 kamera dan roll film Mora (desain sendiri) untuk rak pilihan kamera."""
import cairosvg, os
INK = '#1E1F24'
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main')

def rect(x, y, w, h, r, fill, stroke=INK, sw=5, extra=''):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {extra}/>'

def circ(x, y, r, fill, stroke='none', sw=0, extra=''):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" {extra}/>'

def lens(x, y, r, ring='#C9CCD3'):
    return (circ(x, y, r, ring, INK, 5) + circ(x, y, r * .74, '#2A2B31') + circ(x, y, r * .52, '#15131B')
            + circ(x, y, r * .3, '#34406B') + circ(x - r * .2, y - r * .22, r * .12, '#FFFFFF')
            + circ(x + r * .2, y + r * .22, r * .06, '#FFFFFF', extra='opacity=".7"'))

def compact(body, trim, ring='#C9CCD3', bigflash=False):
    s = rect(66, 52, 52, 22, 6, trim)
    s += rect(30, 66, 300, 170, 26, body)
    s += f'<path d="M33 196h294v14a24 24 0 0 1-24 24H57a24 24 0 0 1-24-24z" fill="{trim}"/>'
    s += rect(52, 88, 74 if bigflash else 50, 36 if bigflash else 24, 6, '#DDEEF7', sw=4)
    s += rect(268, 86, 34, 20, 5, '#35373F', sw=3)
    s += circ(302, 130, 7, '#FF8A1F')
    s += lens(192, 152, 62, ring)
    s += rect(50, 150, 14, 56, 7, trim, sw=3)
    return s

def rangefinder(top, skin):
    s = rect(58, 52, 46, 20, 5, top) + rect(252, 46, 40, 26, 8, top)
    s += rect(30, 68, 300, 170, 18, top)
    s += f'<rect x="33" y="122" width="294" height="84" fill="{skin}"/><path d="M30 122h300M30 206h300" stroke="{INK}" stroke-width="4"/>'
    s += rect(52, 84, 46, 26, 4, '#9CC3DA', sw=4) + rect(116, 88, 26, 18, 3, '#DDEEF7', sw=3)
    s += rect(264, 84, 40, 26, 4, '#2E3138', sw=4)
    s += lens(188, 162, 60)
    return s

def slr(body, trim):
    s = f'<path d="M130 70l18-36a8 8 0 0 1 7-5h50a8 8 0 0 1 7 5l18 36z" fill="{body}" stroke="{INK}" stroke-width="5"/>'
    s += rect(52, 52, 44, 24, 5, trim) + rect(270, 56, 34, 20, 5, trim)
    s += rect(28, 70, 304, 172, 22, body)
    s += f'<rect x="31" y="78" width="298" height="24" fill="{trim}"/>'
    s += rect(40, 114, 46, 112, 14, '#2C2D33', sw=3)
    s += lens(182, 158, 74, trim)
    s += circ(294, 128, 9, '#E5352B')
    return s

def disposable():
    s = rect(74, 58, 40, 16, 4, '#2B2D33')
    s += rect(28, 72, 304, 168, 14, '#F2C230')
    s += '<path d="M31 72h90l-44 165H45a14 14 0 0 1-14-14z" fill="#2F7D62"/>'
    s += rect(48, 92, 66, 34, 5, '#DDEEF7', sw=4)
    s += rect(262, 92, 46, 28, 4, '#2E3138', sw=4)
    s += circ(192, 160, 56, '#202127', INK, 5) + lens(192, 160, 34, '#8C9098')
    s += '<path d="M258 178h52M258 194h40M258 210h46" stroke="#1E1F24" stroke-width="8" stroke-linecap="round"/>'
    return s

def instant():
    s = rect(62, 28, 236, 222, 30, '#F3F0E8')
    s += rect(84, 46, 62, 36, 6, '#DDEEF7', sw=4) + rect(232, 46, 44, 36, 6, '#2E3138', sw=4)
    for i, c in enumerate(['#1F8A8A', '#F29E4C', '#D94F45']):
        s += f'<rect x="{164 + i * 11}" y="175" width="11" height="44" fill="{c}"/>'
    s += lens(180, 128, 58, '#3A3C43')
    s += rect(92, 218, 176, 14, 6, '#202127', sw=3)
    s += circ(98, 118, 14, '#E5352B', INK, 4)
    return s

def camcorder(body, trim, tape=False):
    s = f'<path d="M92 74c8-34 120-38 140 0" fill="none" stroke="{INK}" stroke-width="18" stroke-linecap="round"/>'
    s += f'<path d="M92 74c8-34 120-38 140 0" fill="none" stroke="{trim}" stroke-width="8" stroke-linecap="round"/>'
    s += rect(58, 70, 232, 156, 26, body)
    s += rect(22, 100, 62, 92, 12, trim) + circ(46, 146, 30, '#15131B', INK, 5) + circ(46, 146, 16, '#34406B') + circ(39, 138, 6, '#FFFFFF')
    s += rect(280, 92, 52, 40, 8, '#2A2B31')
    if tape:
        s += rect(118, 116, 134, 76, 8, '#2A2B31', sw=4) + rect(130, 128, 110, 34, 4, '#EDE6D6', sw=3)
        s += circ(156, 176, 9, '#9A9DA6') + circ(214, 176, 9, '#9A9DA6')
    else:
        s += circ(178, 148, 46, trim, INK, 5) + circ(178, 148, 26, '#2A2B31') + circ(178, 148, 8, trim)
    s += circ(258, 208, 9, '#E5352B')
    s += rect(112, 222, 130, 18, 8, trim, sw=4)
    return s

def roll(body, cap, label, text='#FFFFFF'):
    """Kaset roll film dengan lidah film keluar."""
    s = f'<path d="M205 92h112a10 10 0 0 1 10 10v92a10 10 0 0 1-10 10h-112z" fill="#3A2A20" stroke="{INK}" stroke-width="5"/>'
    for i in range(6):
        s += rect(216 + i * 18, 101, 9, 10, 2, '#D9CBB8', 'none', 0) + rect(216 + i * 18, 185, 9, 10, 2, '#D9CBB8', 'none', 0)
    s += rect(100, 38, 54, 24, 6, cap) + rect(62, 58, 156, 22, 8, cap)
    s += rect(68, 76, 144, 150, 10, body)
    s += rect(62, 222, 156, 24, 8, cap)
    s += rect(68, 112, 144, 62, 0, '#F4F0E6', sw=4)
    s += f'<text x="140" y="157" font-family="DejaVu Sans" font-weight="bold" font-size="40" text-anchor="middle" fill="{INK}">{label}</text>'
    s += f'<text x="140" y="207" font-family="DejaVu Sans" font-weight="bold" font-size="20" text-anchor="middle" fill="{text}">35 mm</text>'
    return s

def super8():
    s = rect(150, 170, 58, 78, 14, '#2A2B31')
    s += rect(84, 60, 210, 118, 20, '#8D8F96') + rect(96, 74, 120, 88, 10, '#2F3036', sw=4)
    s += circ(130, 118, 30, '#C9CCD3', INK, 4) + circ(186, 118, 22, '#C9CCD3', INK, 4) + circ(130, 118, 8, INK) + circ(186, 118, 6, INK)
    s += rect(26, 84, 62, 66, 10, '#3A3C43') + lens(52, 117, 34)
    s += rect(290, 80, 34, 30, 8, '#2A2B31') + circ(262, 90, 8, '#E5352B')
    return s

def fisheye():
    s = rect(40, 74, 280, 164, 40, '#3C6E8F') + rect(62, 56, 60, 24, 6, '#2B5169')
    s += rect(56, 92, 44, 28, 6, '#DDEEF7', sw=4)
    s += circ(196, 156, 82, '#2A2B31', INK, 5) + circ(196, 156, 66, '#4A5580') + circ(196, 156, 46, '#2B3358') + circ(196, 156, 22, '#15131B')
    s += f'<path d="M150 134a52 52 0 0 1 40-24" fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round"/>'
    s += circ(230, 184, 7, '#FFFFFF')
    return s

def pixelcam():
    """Kamera mainan kotak dengan lensa bergaya piksel."""
    s = rect(96, 42, 46, 22, 4, '#E5352B') + rect(214, 50, 50, 14, 4, '#2A2B31')
    s += rect(56, 62, 248, 184, 12, '#7E9B5A') + rect(56, 62, 248, 40, 12, '#A8C45A')
    s += rect(76, 74, 40, 18, 2, '#DDEEF7', sw=4)
    for i in range(3):
        s += rect(236 + i * 18, 76, 12, 14, 0, '#2A3A28', 'none', 0)
    s += rect(120, 114, 120, 120, 4, '#2A2B31')
    rows = ['.####.', '##++##', '#+oo+#', '#+oo+#', '##++##', '.####.']
    colors = {'#': '#3C4A6B', '+': '#2B3358', 'o': '#15131B'}
    for y, line in enumerate(rows):
        for x, c in enumerate(line):
            if c in colors:
                s += rect(132 + x * 16, 126 + y * 16, 16, 16, 0, colors[c], 'none', 0)
    s += rect(148, 142, 16, 16, 0, '#FFFFFF', 'none', 0)
    return s

# urutan harus sama dengan Preset.ALL
CAMS = [
    compact('#D5D8DE', '#A7ABB4'),                    # CCD 2004
    compact('#E4CFA3', '#C2A56E'),                    # CCD WARM
    compact('#F2B8C8', '#D98AA1'),                    # PINK Y2K
    compact('#34363E', '#22232A', '#8D9099', True),   # NIGHT FLASH
    compact('#3F6FD1', '#27498F'),                    # CYBER 07
    compact('#9BA59A', '#6E776D'),                    # HP 2003
    compact('#FFD9A0', '#F29E4C'),                    # SUMMER
    roll('#3E8E6B', '#C9CCD3', '200'),                # FILM 200
    roll('#F2B705', '#2B2D33', 'GOLD', INK),          # GOLD 200
    roll('#2F7D4A', '#D8DBE0', '400'),                # HIJAU 400
    roll('#8A3FA0', '#2B2D33', '800'),                # FILM 800
    roll('#16213E', '#E5484D', 'NEON'),               # NEON 800
    disposable(),                                     # DISPOSABLE
    roll('#D9472B', '#E9E4D8', '98'),                 # 1998 CAM
    instant(),                                        # INSTANT
    roll('#C9D8DC', '#8A9AA0', 'YAN', INK),           # YAN
    roll('#C2185B', '#2B2D33', 'LOMO'),               # LOMO
    roll('#232428', '#C9CCD3', 'B&amp;W'),            # MONO
    roll('#8B6B45', '#5C452C', '1920'),               # SEPIA 1920
    camcorder('#CDD0D7', '#9EA2AC'),                  # DV 98
    camcorder('#40424A', '#6C6F79', True),            # VHS
    camcorder('#8E8A82', '#55514B', True),            # TAPE CAM
    camcorder('#7A8CA8', '#4E5C74'),                  # HI8 CAM
    camcorder('#B08D6A', '#6E553D', True),            # BETA 80
    super8(),                                         # SUPER 8
    camcorder('#4F5B45', '#343D2E'),                  # NIGHT VISION
    fisheye(),                                        # FISHEYE
    pixelcam(),                                       # PIXEL
    compact('#D9C6A5', '#8C7A5B'),                    # RETRO NATURAL
    camcorder('#E6E6E3', '#B4B5B0'),                  # CCTV CLEAN
    fisheye(),                                        # CCTV FISHEYE
    roll('#C000A8', '#12C94A', 'BENT'),               # CIRCUIT BENT
    roll('#1B3FB8', '#F2C200', 'MELT'),               # SYNC MELT
    camcorder('#2E3036', '#17181C'),                  # HANDYCAM SR11
    camcorder('#9A2B33', '#641A20'),                  # SX43 CCD
    camcorder('#6B6F78', '#33363D'),                  # VX1000
    roll('#FF4A00', '#3A10C8', 'TRV'),                # TRV TAPELESS
    roll('#00B8D4', '#2B2D33', 'CB 1'),               # CIRCUIT 1
    roll('#E8E8E8', '#111111', 'CB 2', INK),          # CIRCUIT 2
    roll('#39D353', '#2B2D33', 'CB 3', INK),          # CIRCUIT 3
    roll('#FF3FA4', '#3B1E6E', 'CB 4'),               # CIRCUIT 4
    roll('#FFC400', '#2B2D33', 'CB 5', INK),          # CIRCUIT 5
    roll('#C8362E', '#2B2D33', 'LM'),                # LEICA M6
    roll('#2F6BD8', '#2B2D33', 'CT'),                # CONTAX T2
    roll('#E3A000', '#2B2D33', 'MI'),                # MJU II
    roll('#14803C', '#2B2D33', 'YT'),                # YASHICA T4
    roll('#7A3FD0', '#2B2D33', 'CA1'),                # CANON AE-1
    roll('#D9542B', '#2B2D33', 'NF'),                # NIKON FM2
    roll('#0F8C86', '#2B2D33', 'PK'),                # PENTAX K1000
    roll('#B03070', '#2B2D33', 'HAS'),                # HASSELBLAD
    roll('#55606E', '#2B2D33', 'ROL'),                # ROLLEIFLEX
    roll('#8A5A2B', '#2B2D33', 'MR'),                # MAMIYA RB67
    roll('#C8362E', '#2B2D33', 'H1'),                # HOLGA 120
    roll('#2F6BD8', '#2B2D33', 'DF'),                # DIANA F+
    roll('#E3A000', '#2B2D33', 'QUI'),                # QUICKSNAP
    roll('#14803C', '#2B2D33', 'SX-'),                # SX-70
    roll('#7A3FD0', '#2B2D33', 'P6'),                # POLAROID 600
    roll('#D9542B', '#2B2D33', 'IM'),                # INSTAX MINI
    roll('#0F8C86', '#2B2D33', 'PIN'),                # PINHOLE
    roll('#B03070', '#2B2D33', 'DAG'),                # DAGUERREO
    roll('#55606E', '#2B2D33', 'TIN'),                # TINTYPE
    camcorder('#8A5A2B', '#2C2E34'),              # BOLEX H16
    camcorder('#C8362E', '#2C2E34'),              # ARRIFLEX SR
    camcorder('#2F6BD8', '#2C2E34'),              # BEAULIEU 4008
    camcorder('#E3A000', '#2C2E34'),              # CANON 814
    camcorder('#14803C', '#2C2E34'),              # KODAK SUPER8
    camcorder('#7A3FD0', '#2C2E34'),              # KRASNOGORSK K3
    camcorder('#D9542B', '#2C2E34'),              # VX2100
    camcorder('#0F8C86', '#2C2E34'),              # CANON XL1
    camcorder('#B03070', '#2C2E34'),              # DVX100
    camcorder('#55606E', '#2C2E34'),              # JVC VHS-C
    camcorder('#8A5A2B', '#2C2E34'),              # PANASONIC M7
    camcorder('#C8362E', '#2C2E34'),              # BETACAM SP
    camcorder('#2F6BD8', '#2C2E34'),              # IKEGAMI TUBE
    camcorder('#E3A000', '#2C2E34'),              # CCTV TUBE
    camcorder('#14803C', '#2C2E34'),              # PXL2000
    camcorder('#7A3FD0', '#2C2E34'),              # MAVICA
    roll('#D9542B', '#2B2D33', 'THE'),                # THERMAL
    roll('#0F8C86', '#2B2D33', 'CP'),                # CROSS PROCESS
    roll('#B03070', '#2B2D33', 'AER'),                # AEROCHROME
    roll('#55606E', '#2B2D33', 'CYA'),                # CYANOTYPE
    roll('#8A5A2B', '#2B2D33', 'RIS'),                # RISOGRAPH
    roll('#C8362E', '#2B2D33', 'DAT'),                # DATAMOSH
    roll('#2F6BD8', '#2B2D33', 'PS'),                # PIXEL SORT
    roll('#E3A000', '#2B2D33', 'AC'),                # ASCII CAMERA
    roll('#14803C', '#2B2D33', 'KAL'),                # KALEIDOSCOPE
    roll('#7A3FD0', '#2B2D33', 'LEN'),                # LENSBABY
    roll('#D9542B', '#2B2D33', 'ANA'),                # ANAMORPHIC
    roll('#0F8C86', '#2B2D33', 'SD'),                # SPLIT DIOPTER
    roll('#B8FF1A', '#2A0A4A', 'A400', INK),          # CIRCUIT A400
    camcorder('#14803C', '#2C2E34'),              # AUDIO BEND
    camcorder('#7A3FD0', '#2C2E34'),              # CCTV PIGEON
    camcorder('#D9542B', '#2C2E34'),              # TOY BENT
    camcorder('#0F8C86', '#2C2E34'),              # PISTOL RIG
    camcorder('#B03070', '#2C2E34'),              # SMX-F300 BENT
    camcorder('#55606E', '#2C2E34'),              # COOLPIX 3100 BENT
    camcorder('#8A5A2B', '#2C2E34'),              # PVX2170
    camcorder('#C8362E', '#2C2E34'),              # HVX202 ZOMBIE TV
    camcorder('#2F6BD8', '#2C2E34'),              # EASYCAP CHAIN
    camcorder('#E3A000', '#2C2E34'),              # TRV9
    camcorder('#14803C', '#2C2E34'),              # TRV107
    camcorder('#7A3FD0', '#2C2E34'),              # TRV240E D8
    camcorder('#D9542B', '#2C2E34'),              # CCD-TRV21E
    camcorder('#0F8C86', '#2C2E34'),              # PC330
    camcorder('#B03070', '#2C2E34'),              # FISHEYE CAM
    camcorder('#55606E', '#2C2E34'),              # NV-GS320
    camcorder('#8A5A2B', '#2C2E34'),              # CCD SMEAR
    camcorder('#C8362E', '#2C2E34'),              # CAMCORDER LCD
    camcorder('#2F6BD8', '#2C2E34'),              # DIRTY HEAD
    camcorder('#E3A000', '#2C2E34'),              # ANALOG HORROR
    camcorder('#14803C', '#2C2E34'),              # MINIDV TC BREAK
    compact('#F6F5F1', '#C9C8C2'),                    # NATURAL
]
os.makedirs(os.path.join(ROOT, 'res', 'drawable-xxhdpi'), exist_ok=True)
for i, body in enumerate(CAMS):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="360" height="270" viewBox="0 0 360 270">{body}</svg>'
    cairosvg.svg2png(bytestring=svg.encode(), write_to=os.path.join(ROOT, 'res/drawable-xxhdpi', f'cam_{i}.png'))
