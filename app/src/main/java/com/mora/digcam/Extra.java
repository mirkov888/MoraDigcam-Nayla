package com.mora.digcam;

/**
 * Preset tambahan versi 4.0. Tiap baris: nama | keterangan | resep.
 * Resep: c kontras, s saturasi, b terang, t hangat, i tint, f pudar, g grain, v vinyet, ab aberasi, bl bloom,
 * sh tajam, so lembut, sc scanline, le light leak, mo hitam putih, cu kurva, ga gain, sr/hl warna bayangan/terang,
 * ch bintik warna, fr fringe, sm smear, ba barrel, fl flash, ni night, ta pita, ha halation, px piksel,
 * fe fisheye, du debu, we getar film, be halus kulit.
 * tone gradasi 3 warna (+ tekstur, tepi, efek khusus), mx matriks warna, pal palet/dither, print mesin cetak,
 * edge garis, opt optik, scr sinyal/layar. amt tetap diatur slider kekuatan filter.
 */
final class Extra {
    private static final String[] GROUPS = {"FILM STOK", "ANTIK", "LENSA", "SAINS", "CETAK", "TOY", "VIDEO", "SINEMA"};
    private static final int[] CAT = {Preset.FILM, Preset.FILM, Preset.DIGICAM, Preset.KHUSUS, Preset.FX, Preset.DIGICAM, Preset.TAPE, Preset.FILM};

    private static final String[][] DATA = {
    { // FILM STOK
        "CINESTILL 800T|Tungsten, halation merah|t:-.10 c:1.07 s:1.02 g:.14 ha:1.0 bl:.3 cu:.2 sr:0,.02,.06 v:.25",
        "PORTRA 400|Kulit lembut, hijau kalem|c:.96 s:.92 b:.03 t:.04 f:.07 g:.09 cu:.14 sr:.01,.02,.02 hl:.05,.02,-.02",
        "EKTAR 100|Warna pekat, halus|c:1.14 s:1.28 g:.04 sh:.4 cu:.3 t:.02 sr:-.01,0,.02 hl:.02,0,-.02",
        "VELVIA 50|Slide jenuh, langit dalam|c:1.22 s:1.45 g:.03 cu:.4 i:.04 sr:0,-.01,.03 v:.22",
        "PROVIA 100F|Slide netral sejuk|c:1.12 s:1.12 g:.03 t:-.03 cu:.28 sh:.3",
        "ILFORD HP5|Hitam putih klasik 400|mo:1 c:1.10 g:.15 cu:.28 b:.02",
        "KODAK TRI-X|Hitam putih berkarakter|mo:1 c:1.30 g:.19 cu:.45 v:.28",
        "DELTA 3200|Grain besar, malam|mo:1 c:1.08 g:.34 b:.07 f:.05 bl:.2",
        "T-MAX 100|Hitam putih sangat halus|mo:1 c:1.18 g:.035 sh:.55 cu:.3",
        "FUJI ACROS|Hitam dalam, butir halus|mo:1 c:1.24 b:-.02 g:.05 sh:.45 cu:.38 sr:-.02,-.02,-.02",
        "ORTHO FILM|Buta merah, kulit gelap|mx:0,.45,.55,0,0,.45,.55,0,0,.45,.55,0 c:1.22 g:.09 cu:.3",
        "LOMO PURPLE|Hijau jadi ungu|mx:.75,.45,-.2,0,.1,.45,.45,0,.05,.85,.1,0 c:1.1 s:1.1 g:.12 v:.3",
        "LOMO TURQUOISE|Kulit jadi biru toska|mx:0,.1,.9,0,.1,.85,.05,0,.9,.1,0,0 c:1.08 g:.12 v:.25",
        "METROPOLIS|Kota pudar dingin|c:1.2 s:.55 i:-.05 t:-.02 f:.05 g:.14 sr:-.02,.03,.03 hl:.03,.02,-.04",
        "ROLLEI INFRARED|Daun putih, langit hitam|mx:.3,1.4,-.7,0,.3,1.4,-.7,0,.3,1.4,-.7,0 c:1.22 g:.13 bl:.45",
        "KODAK HIE IR|Inframerah berpendar|mx:.4,1.3,-.6,.03,.4,1.3,-.6,.03,.4,1.3,-.6,.03 g:.26 ha:.9 bl:.8 so:.18",
        "ILFORD SFX|Inframerah dekat, lembut|mx:.75,.55,-.3,0,.75,.55,-.3,0,.75,.55,-.3,0 c:1.18 g:.1 cu:.2",
        "XRAY FILM|Film rontgen biru|tone:e9f6ff,5f8fa8,050c14,.05,0,0 so:.2 g:.07 bl:.3",
        "AERIAL FILM|Foto udara keras|mo:1 c:1.45 sh:.8 g:.1 cu:.25 v:.35",
        "MICROFILM|Arsip kontras tinggi|mo:1 c:1.95 b:.03 g:.16 du:.6 v:.3",
        "SVEMA 64|Stok Soviet hangat kehijauan|c:.98 s:.82 t:.03 i:-.07 f:.09 g:.17 du:.3 le:.12",
        "ORWO NC19|Stok Jerman Timur|c:1.04 s:.88 t:-.02 i:.05 f:.08 g:.13 sr:.02,0,.04 hl:.03,.01,-.03",
        "FOMAPAN 400|Hitam putih lawas Ceko|mo:1 c:1.02 g:.22 f:.08 ha:.35 cu:.18",
    },
    { // ANTIK & PROSES ALTERNATIF
        "AMBROTYPE|Kolodion di kaca hitam|tone:070605,4a4238,cfc6b0,.12,1,0 so:.2 v:.35 du:.4",
        "FERROTYPE|Pelat besi abu|tone:0f0e0d,57534c,b9b2a2,.18,1,0 c:1.1 du:.6",
        "ALBUMEN|Kertas putih telur|tone:2a140c,8a5a38,f3e3bf,.07,4,0 so:.12 f:.04",
        "SALT PRINT|Cetak garam lembut|tone:3a1f18,8c6250,efe3d0,.22,2,0 so:.3 c:.95",
        "CARBON PRINT|Hitam karbon pekat|tone:050403,4a3c34,ece4d6,.05,3,0 c:1.15",
        "GUM BICHROMATE|Pigmen kuas berlapis|tone:172238,8a6f66,e9ddc0,.3,2,2 so:.25",
        "PLATINUM PRINT|Abu halus kaya nada|tone:17161a,77736c,f1eee4,.04,3,0 c:.94",
        "PALLADIUM|Cokelat hangat halus|tone:1d130d,8a715b,f4ead9,.05,3,0 c:.96",
        "KALLITYPE|Cokelat besi-perak|tone:2b160e,9a6846,f0dfc4,.12,2,0",
        "VAN DYKE BROWN|Cokelat tua pekat|tone:1c0b04,6e3d1f,ecd9bb,.14,2,0 c:1.12",
        "CHRYSOTYPE|Emas: ungu dan biru|tone:1e1230,6b4a7a,ece4ea,.12,2,0",
        "BROMOIL|Sapuan tinta bintik|tone:120e0a,70604c,e4d9c2,.18,4,2 so:.2 g:.12",
        "PHOTOGRAVURE|Cetak pelat tembaga|tone:0d0b08,6a604e,efe8d4,.2,3,0 sh:.5",
        "COLLOTYPE|Butir retikulasi halus|tone:1a1715,85796a,eee6d6,.42,3,0",
        "WOODBURYTYPE|Ungu cokelat mulus|tone:1a0c14,75485a,ecdcd2,.01,3,0 so:.15",
        "PHOTOGRAM|Bayangan putih Man Ray|tone:f4f1e8,3a3a3c,050505,.06,0,0 c:1.4 bl:.35",
        "CHEMIGRAM|Noda kimia di kertas|tone:241a2e,a07a52,e8e4d0,.1,3,4 c:1.15",
        "LUMEN PRINT|Ungu merah muda pudar|tone:4a2a4e,a9707a,f0d2c0,.08,3,4 so:.2",
        "PHYTOGRAM|Jejak daun di film|tone:0c140c,5a6b3a,e6dfb8,.3,1,4",
        "ANTHOTYPE|Pewarna bunga pudar|tone:6e3a62,c08aa6,f4ecd8,.14,2,0 c:.82 f:.08 so:.3",
        "CHLOROPHYLL|Dicetak di daun|tone:163312,4f8a34,d6e894,.34,4,0 so:.2",
        "CLICHE VERRE|Goresan di pelat kaca|edge:0,2a1d14,efe4cc g:.1 v:.2",
        "GLASS NEGATIVE|Negatif kaca retak|tone:141210,6f6a60,e4ded0,.1,1,3 du:.7",
        "WET PLATE|Kolodion basah bernoda|tone:0b0908,6b5b48,e6dcc4,.14,1,4 so:.2 du:.5 v:.3",
        "DRY PLATE|Pelat kering 1880|tone:131211,6e6b66,e2e0da,.2,1,0 du:.35 c:1.08",
        "BARYTA|Cetak perak gelatin|mo:1 c:1.2 cu:.4 sh:.35 g:.05 hl:.02,.015,0",
        "CONTACT PRINT|Tajam, bingkai putih|tone:0a0a0a,7a7a7a,fafaf6,.03,3,0 sh:.7",
        "SAFELIGHT|Merah kamar gelap|tone:050000,7a0d06,ff4a30,.08,0,0 g:.14",
        "TEST STRIP|Strip uji eksposur|mo:1 c:1.1 opt:8 g:.08",
        "HAND COLORED|Diwarnai tangan|s:.38 c:.95 f:.09 t:.07 so:.15 g:.1 sr:.05,.02,0 hl:.05,0,-.05 be:.5",
        "SELENIUM TONE|Ungu selenium|tone:12081a,6d5a68,efeae4,.04,0,0 c:1.14",
        "SPLIT TONE|Bayangan biru, terang hangat|mo:1 c:1.1 sr:-.05,0,.14 hl:.12,.04,-.08 g:.08",
        "LITH PRINT|Butir kasar merah jingga|tone:080402,b4633a,f8e2c4,.55,0,0 c:1.3 g:.2",
        "SABATTIER|Solarisasi Sabattier|tone:060606,8d8d88,f6f6ee,.05,0,1 c:1.3",
        "RETICULATION|Emulsi retak kerut|tone:100e0c,77706a,eae4da,.75,0,0 g:.2",
        "MORDANCAGE|Emulsi terkelupas|tone:100b08,7d6a55,e8ddc8,.2,1,3 so:.2 ab:.002",
        "BLEACH ETCH|Dikikis pemutih|tone:241c14,d0bfa0,fbf8ee,.35,1,2 c:1.25",
        "EMULSION LIFT|Emulsi dipindah, keriput|c:.92 s:.9 f:.1 t:.05 so:.25 opt:19 g:.09 v:.3 le:.2",
        "SX70 MANIPULATE|Polaroid diulek|opt:19 so:.35 c:1.05 s:1.15 t:.03 bl:.25 g:.1",
        "FILM SOUP|Direndam sup, warna bocor|le:1 ab:.006 s:1.3 t:.03 i:.05 g:.18 du:.6 ha:.4",
        "REDSCALE|Dibalik, serba merah|mx:.55,.55,.1,.04,.15,.42,.02,0,.02,.05,.06,0 c:1.12 g:.14",
        "EXPIRED FILM|Kedaluwarsa, magenta pudar|c:.9 s:.82 i:.12 f:.16 g:.2 le:.35 sr:.03,-.01,.05",
        "PUSH PROCESS|Didorong dua stop|c:1.34 s:1.1 b:.06 g:.26 cu:.3 sr:-.02,.01,.03",
        "STAND DEVELOP|Halo lembut di tepi|mo:1 c:.95 sh:1.1 g:.13 ha:.3",
        "BLEACH BYPASS|Perak tertinggal|c:1.38 s:.48 cu:.3 g:.12 b:-.02",
        "E6 CROSS C41|Silang slide ke negatif|mx:1.18,0,-.08,-.02,-.02,1.12,0,.02,0,.1,.72,.08 c:1.2 s:1.18 g:.11",
        "KODACHROME|Merah kaya, biru dalam|mx:1.14,-.08,-.04,0,-.03,1.03,0,0,-.02,-.06,1.06,0 c:1.14 s:1.08 cu:.3 g:.07 t:.03",
        "TECHNI 2STRIP|Merah dan hijau saja|mx:1,0,0,0,0,.75,.25,0,0,.68,.22,.03 c:1.1 g:.1 v:.2",
        "TECHNI 3STRIP|Warna Hollywood menyala|mx:1.35,-.25,-.1,0,-.2,1.35,-.15,0,-.1,-.3,1.4,0 c:1.1 g:.06 bl:.15",
        "CINECOLOR|Jingga dan biru|mx:.95,.05,0,.02,.35,.5,.15,0,0,.25,.75,0 c:1.08 g:.11 du:.25",
        "DUFAYCOLOR|Mosaik warna 1930-an|scr:4 s:1.15 f:.1 g:.08",
        "AUTOCHROME|Butir pati warna-warni|c:.92 s:.82 t:.06 f:.07 so:.3 g:.12 ch:.3 v:.35",
        "PROKUDIN GORSKY|Trikromi, tepi bergeser|ab:.012 s:1.15 c:1.12 t:.02 g:.1 du:.5 v:.4",
        "EASTMAN FADED|Film pudar magenta|mx:1.05,.05,0,.05,.05,.72,.05,0,.05,.05,.85,.04 c:.9 f:.08 g:.12",
        "NITRATE DECAY|Nitrat membusuk|tone:0e0a06,7a6038,ecd9a8,.2,4,4 we:.7 du:1",
        "VINEGAR SYNDROME|Asetat asam, melengkung|mx:.8,.15,0,.05,0,.9,0,0,.1,.1,.95,.08 opt:19 i:.08 f:.1 g:.14 du:.6",
        "MOLDY FILM|Berjamur|c:.95 s:.85 f:.08 du:1 g:.16 le:.25 sr:0,.04,0 v:.3",
        "SCRATCHED NEG|Negatif penuh gores|mo:1 c:1.15 du:1 we:.4 g:.16",
        "DUSTY DARKROOM|Debu kamar gelap|du:.85 g:.1 c:1.06 s:.8 t:.05 v:.35",
    },
    { // LENSA & OPTIK
        "PETZVAL|Bokeh berputar|opt:0 v:.45 t:.03 c:1.06",
        "HELIOS 44|Swirl Soviet hangat|opt:0 t:.07 s:1.12 bl:.25 v:.3 ha:.2",
        "TRIOPLAN|Bokeh gelembung sabun|opt:2 s:1.08 t:.02 v:.2",
        "MIRROR LENS|Bokeh donat|opt:1 c:1.1 t:-.02 v:.3",
        "THORIUM LENS|Lensa menguning|t:.16 s:.95 c:1.08 bl:.2 v:.25 ha:.2",
        "FUNGUS LENS|Jamur, kabut putih|so:.42 bl:.75 f:.12 c:.88 du:.5",
        "DECEMENTED|Elemen lepas, pelangi|so:.3 ab:.012 bl:.5 opt:6 c:.95",
        "FREELENSING|Fokus miring, bocor cahaya|opt:11 le:.55 t:.04 c:1.05",
        "REVERSE MACRO|Lensa dibalik|opt:12 sh:.8 v:.35 c:1.1",
        "TILT SHIFT|Dunia jadi miniatur|opt:4 s:1.35 c:1.16 b:.02",
        "STAR FILTER|Bintang di titik terang|opt:3 c:1.08 b:-.02",
        "BLACK MIST|Cahaya mengembang halus|bl:.85 so:.12 c:.94 f:.04 ha:.35",
        "FOG FILTER|Kabut putih|so:.35 bl:.9 f:.2 c:.82 b:.03 s:.88",
        "RAINBOW FILTER|Pelangi melengkung|opt:6 bl:.25 s:1.05",
        "CENTER SPOT|Tengah tajam, tepi ungu|opt:7 bl:.3",
        "GRADUATED ND|Langit jingga bertahap|opt:8 c:1.08 s:1.08",
        "POLARIZER|Langit biru pekat|opt:9 s:1.18 c:1.1",
        "OVAL BARREL|Lengkung oval lebar|ba:.55 v:.5 ab:.003 c:1.06",
        "PRISM SHIFT|Pelangi prisma di tepi|ab:.022 bl:.2 s:1.12",
        "MICROSCOPE|Bidang pandang bulat|opt:12 sh:.9 c:1.2 s:.8 i:.04 v:.55 g:.09",
        "TELESCOPE|Teropong malam berbintang|opt:20 c:1.18 b:-.04 g:.12 t:-.05",
        "LIGHT TRAILS|Jejak lampu panjang|opt:13 c:1.15 s:1.2",
        "ICM PAINTERLY|Sapuan kamera vertikal|opt:14 s:1.15 c:1.08",
        "SLIT SCAN|Waktu terpelintir|opt:15 s:1.1 c:1.1",
        "REAR CURTAIN|Flash dengan jejak geser|opt:13 fl:.8 c:1.1",
        "FLASH BULB|Magnesium putih menyilaukan|fl:1 b:.07 c:1.24 s:.75 g:.14 v:.45 t:.05",
        "ROLLING SHUTTER|Gambar goyang jeli|opt:19 sh:.3",
        "LENTICULAR|Garis 3D berlapis|opt:21 s:1.2 sh:.4",
        "WIGGLE 3D|Goyang empat lensa|opt:16 t:.04 g:.1 v:.2",
        "ANAGLYPH 3D|Merah dan sian|opt:10 c:1.08",
        "LITTLE PLANET|Planet kecil 360|opt:5 s:1.2 c:1.08",
        "ZONE PLATE|Pendar cincin lembut|so:.55 bl:1 ha:.5 v:.55 c:1.1 g:.08",
        "CAMERA OBSCURA|Proyeksi redup di dinding|so:.5 v:.8 c:.95 b:-.04 t:.05 g:.12 s:.8",
        "PERISCOPE|Lubang periskop|opt:17 g:.14 c:1.1 s:.55 i:-.08 v:.6",
        "LARGE FORMAT|Detail 8x10, bidang tipis|opt:4 sh:.9 c:1.06 s:.9 g:.02 v:.3",
    },
    { // SAINS & SENSOR
        "WHITE PHOSPHOR|Night vision Gen 3|tone:010408,52707c,e2fbff,.12,0,0 g:.2 bl:.45 v:.55 b:.08",
        "INTENSIFIER GEN1|Penguat cahaya lama|tone:010500,2a7a1c,c8ff9a,.2,0,0 g:.34 bl:.8 so:.25 v:.7 b:.1 ba:.12",
        "SWIR INGAAS|Inframerah gelombang pendek|mx:.8,.4,-.2,.02,.8,.4,-.2,.02,.8,.4,-.2,.02 c:1.2 so:.2 g:.11 v:.3",
        "UV FLUORESCENCE|Berpendar di bawah UV|mx:.25,0,.45,0,0,.9,.15,-.04,.1,.1,1.35,.04 c:1.3 b:-.1 bl:.5 s:1.3",
        "FULL SPECTRUM|Kamera konversi|mx:1,.3,0,.04,.2,.75,.2,0,.1,.25,.9,.08 i:.1 bl:.25",
        "IR 720NM|Langit cokelat, daun krem|mx:0,.15,.9,.02,.1,.85,.05,0,.85,.2,-.05,0 c:1.1 s:.75 bl:.3",
        "IR 850NM|Inframerah monokrom|mx:.55,1,-.55,0,.55,1,-.55,0,.55,1,-.55,0 c:1.3 bl:.35 g:.08",
        "NDVI|Peta kesehatan tanaman|mx:1.9,-1.6,-.1,.45,-1.2,2.1,-.3,.22,-.4,-.4,.9,.05 s:1.35 c:1.15",
        "HYPERSPECTRAL|Pita warna palsu|mx:-.2,.4,1,0,1.2,-.3,.1,0,.1,1.1,-.3,.05 s:1.4 c:1.15",
        "LIDAR DEPTH|Garis kontur kedalaman|edge:3,000000,05030f c:1.2",
        "TOF DEPTH|Peta jarak warna|mo:1 so:.65 tone:1a0a7a,19c7a0,fff03a,0,0,0",
        "DOT PROJECTOR|Titik cahaya terstruktur|edge:4,000000,02030a c:1.3",
        "WIREFRAME|Rangka fotogrametri|edge:2,38f0c0,04121a",
        "POINT CLOUD|Awan titik 3D|edge:4,000000,000000 s:1.2",
        "KIRLIAN|Korona listrik|edge:0,8fd6ff,05021a bl:.9 g:.12",
        "AURA CAMERA|Aura warna lembut|le:1 so:.35 bl:.6 s:1.2 opt:7 g:.1",
        "SCHLIEREN|Aliran udara terlihat|mx:.6,-.6,.2,.5,-.2,.6,-.4,.5,.3,-.2,.5,.42 c:1.4 sh:1.2 opt:12",
        "SHADOWGRAPH|Bayangan gelombang|tone:000000,9a9a92,f8f8ee,.05,0,0 c:1.5 sh:1.4 opt:17",
        "XRAY SCAN|Tembus pandang rontgen|tone:dff3ff,3d6f8c,01060c,0,0,0 sh:.8 bl:.3",
        "CT SLICE|Irisan CT scan|mo:1 c:1.4 opt:17 so:.15 g:.12",
        "MRI SCAN|Irisan MRI lembut|tone:000000,6d6d70,f2f2f4,.16,0,0 opt:17 so:.3",
        "ULTRASOUND|Sonogram berbintik|tone:000000,5a574a,efe8cc,.9,0,0 so:.45 g:.3 v:.75",
        "ENDOSCOPE|Kamera dalam tubuh|opt:17 ba:.3 t:.09 i:.05 s:1.15 bl:.35",
        "BORESCOPE|Kamera pipa|opt:17 mo:1 ba:.35 g:.18 c:1.2",
        "PHASE CONTRAST|Halo sel hijau kelabu|tone:1c241c,8c9a86,f0f4e4,.1,0,0 sh:1.6 opt:17",
        "CONFOCAL|Fluoresensi sel|mx:1.3,-.6,-.2,-.06,-.4,1.5,-.4,-.06,-.2,-.4,1.6,-.04 c:1.4 bl:.6 opt:12",
        "SEM ELECTRON|Mikroskop elektron|mo:1 sh:1.8 c:1.35 g:.14 cu:.2 v:.35",
        "LANDSAT|Citra satelit warna palsu|mx:-.3,1.5,-.2,.05,.9,.1,0,0,0,.2,.8,.04 c:1.2 sh:.7",
        "ISS CUPOLA|Jendela stasiun antariksa|opt:17 t:-.04 c:1.16 s:1.15 bl:.3",
        "HUBBLE PALETTE|Emas dan sian nebula|mx:.9,.45,-.1,0,.3,.75,0,0,-.1,.35,.85,.05 s:1.5 c:1.2 opt:3 bl:.3",
        "JWST INFRARED|Jingga, bintang berduri|tone:08102a,b4562e,ffe6b0,.04,0,0 opt:3 bl:.4",
        "RADIO TELESCOPE|Peta sinyal radio|mo:1 so:.7 tone:02001c,c22a58,ffe86a,.1,0,0 px:120",
        "WEATHER CAM|Kamera cuaca publik|px:420 c:.92 s:.8 so:.2 f:.08 ch:.12 ba:.22",
        "FPV ANALOG|Sinyal drone bersalju|scr:7 sc:.4 ab:.005 ba:.25",
        "FPV DIGITAL|Drone digital lebar|ba:.35 sh:.9 s:1.18 c:1.1",
        "DRONE THERMAL|Panas dari udara|tone:02021a,c2301a,fff6b0,.03,0,0 c:1.3 sh:.6",
    },
    { // CETAK & MESIN
        "XEROX|Fotokopi kontras|print:2,0,141416,eceae2 g:.1",
        "FAX|Garis faks termal|print:4,0,222228,e6e4da",
        "RECEIPT CAM|Cetakan struk kasir|print:3,0,3a3a44,f1eee6",
        "GAME BOY PRINT|Struk 4 abu kebiruan|pal:0,5,2b3650,dfe7ec c:.95 b:.04",
        "HALFTONE NEWS|Koran titik kasar|print:0,115,1c1a18,d9d2bd g:.07",
        "SCREEN PRINT|Sablon titik warna|print:1,85,000000,f4efe0 c:1.2 s:1.3",
        "OFFSET CMYK|Majalah titik halus|print:1,175,000000,fbf8f0 c:1.05",
        "BLUEPRINT|Cetak biru diazo|edge:2,dceaff,0d3a8c",
        "PHOTOSTAT|Salinan putih di hitam|print:2,0,f0ece0,101010 g:.08",
        "MICROFICHE|Kartu mikro negatif|tone:d8e8ff,3a4a66,05080f,.08,0,0 c:1.6 px:400 du:.4",
        "PUNCH CARD|Lubang kartu data|pal:9,11 c:1.6 b:-.03",
        "BRAILLE DOT|Titik timbul|pal:8,11 c:1.4 b:.04",
        "EMOJI MOSAIC|Bulatan warna|pal:10,15 s:1.35",
        "LEGO MOSAIC|Balok bertitik|pal:6,17 s:1.25 c:1.1",
        "CROSS STITCH|Kristik benang|pal:7,11 s:1.2",
        "DITHER 1BIT|Hitam putih Bayer|pal:0,4,111111,f2f0e8 c:1.15",
        "ATKINSON MAC|Macintosh 1984|pal:5,3 c:1.1 b:.03",
        "CGA|Empat warna PC lama|pal:1,5 c:1.15",
        "EGA|Palet DOS|pal:2,5 s:1.25",
        "GAME BOY LCD|Hijau saku|pal:3,7 c:1.1",
        "VIRTUAL BOY|Merah hitam|pal:4,5 c:1.2",
        "AMBER TERMINAL|Monokrom jingga|pal:0,3,140800,ffb428 sc:.3 bl:.35",
        "VECTREX|Garis vektor menyala|edge:0,d8f4ff,000008 bl:.8 sc:.2",
        "OSCILLOSCOPE|Jejak fosfor hijau|edge:0,48ff76,011006 bl:.9 g:.08",
        "SONAR|Pantulan biru laut|tone:000812,0b5a78,9fffe8,.3,0,0 opt:17 so:.3",
        "ECG TRACE|Monitor jantung|edge:2,7dff8a,020c04 sc:.3",
    },
    { // TOY, HP LAMA, SPY
        "110 POCKET|Frame kecil grain kasar|g:.26 px:520 so:.2 c:1.1 s:1.05 t:.05 v:.45 le:.15",
        "126 INSTAMATIC|Kotak pudar 1970|t:.09 f:.12 s:1.08 g:.14 so:.18 v:.35 fl:.4",
        "DISC CAMERA|Negatif cakram mungil|g:.3 px:430 c:1.18 s:.9 i:.05 so:.15 fl:.5",
        "APS ADVANTIX|Bersih era 1996|c:1.05 s:1.08 t:.02 g:.06 fl:.35 sh:.3 hl:.02,.01,-.02",
        "MINOX SPY|Kamera mata-mata|mo:1 g:.28 c:1.25 px:560 v:.45 du:.4",
        "KEYCHAIN VGA|Gantungan kunci 0.3MP|px:240 c:1.15 s:1.25 ch:.35 ab:.006 i:.05 bl:.3",
        "CHOBI CAM|Mame cam mungil|px:300 so:.22 s:1.15 t:.04 v:.4 bl:.35 ch:.2",
        "BARBIE TOY|Pink plastik manis|i:.17 b:.05 c:.95 bl:.5 so:.25 px:360 v:.25 hl:.08,-.02,.06",
        "BRICK TOY CAM|Kamera balok mainan|pal:6,7 s:1.3 c:1.12",
        "KIDIZOOM|Kamera anak warna cerah|s:1.55 c:1.2 px:320 b:.04 sh:.6",
        "DSI CAMERA|0.3MP konsol genggam|px:256 c:1.05 s:1.1 so:.1 sh:.4 t:-.04",
        "3DS 3D|Dua lensa konsol|px:380 opt:10 s:1.1",
        "PSP GO CAM|Kamera tempel konsol|px:480 c:1.1 s:.92 t:-.06 ch:.2 sh:.5",
        "EYETOY|Webcam konsol 2003|px:320 s:1.2 c:.95 b:.06 ch:.3 sc:.2 bl:.4",
        "QUICKCAM 1994|Webcam bola abu-abu|mo:1 px:160 c:1.2 g:.14",
        "QUICKTAKE|Kamera digital perintis|px:480 c:1.02 s:.85 t:.03 ch:.22 so:.12",
        "CASIO QV10|LCD digicam pertama|px:320 s:1.3 i:.07 c:1.12 sh:.7 ch:.2",
        "SHARP J SH04|Kamera HP pertama|px:128 s:1.15 c:1.15 ch:.2",
        "NOKIA N95|Ponsel 5MP 2007|c:1.12 s:1.2 sh:.9 t:-.02 g:.05 v:.2",
        "IPHONE 2G|2MP lembut kekuningan|c:1.02 s:.9 t:.08 so:.18 f:.05 g:.07 v:.3 px:720",
        "RAZR VGA|HP lipat biru|px:200 t:-.09 c:1.18 s:.85 ch:.3 sm:.3",
        "FLIP MINO|Kamera saku video|px:540 s:1.18 c:1.1 sh:.45 ba:.08",
        "KODAK ZI8|HD saku jingga|s:1.14 c:1.08 sh:.6 t:.05",
        "SANYO XACTI|Pistol grip 2005|s:1.1 c:1.04 sh:.35 b:.03 bl:.25 px:640",
        "SONY BLOGGIE|Vlog saku awal|s:1.22 c:1.12 sh:.5 t:-.03 ba:.14",
        "ACTION CAM|Lensa lebar petualang|ba:.5 sh:.9 s:1.3 c:1.16 v:.2",
        "DASHCAM|Kamera dasbor|ba:.28 px:600 c:1.14 s:.82 sh:.6 t:-.03 g:.08",
        "BODYCAM|Kamera badan petugas|fe:.55 px:460 s:.7 c:1.1 g:.14 sc:.2",
        "DOORBELL CAM|Bel pintu cembung|fe:1 px:560 s:.78 b:.05 c:1.05 t:-.03",
        "TRAIL CAM|Kamera jebakan hutan|mo:1 fl:1 c:1.25 g:.22 px:640 v:.55",
        "SPY PEN|Kamera pulpen|px:220 ch:.4 c:1.2 so:.15 ab:.008 v:.5 i:-.06",
        "BUTTON CAM|Lensa kancing|opt:17 px:300 g:.2 s:.8",
        "WATCH CAM|Kamera jam tangan|px:96 s:1.1 c:1.2",
        "GLASSES CAM|Kamera kacamata|ba:.2 px:500 c:1.06 s:.95 v:.5 sh:.35",
    },
    { // VIDEO, TAPE, BROADCAST
        "UMATIC|Kaset 3/4 inci|ta:.55 so:.35 s:.85 c:.98 f:.08 ab:.005 sc:.25 t:.04",
        "BETAMAX|Pita rumah 1975|ta:.7 so:.45 s:1.12 t:.07 i:.03 sc:.35 ab:.006 g:.12",
        "VIDEO8|Handycam 8mm awal|ta:.6 so:.38 s:.95 i:.05 c:.95 f:.07 g:.14 sc:.3",
        "DIGITAL8|Digital di kaset Hi8|px:540 s:1.04 c:1.05 sh:.45 sm:.25 t:-.02",
        "DIGI BETACAM|Siaran bersih|s:1.08 c:1.08 sh:.4 cu:.22 g:.03",
        "MICROMV|Kaset mungil Sony|px:460 s:1.1 sh:.3 ch:.15 i:-.03",
        "LASERDISC|Cakram besar analog|so:.18 s:1.08 sc:.2 ab:.004 c:1.06 scr:3",
        "CED VIDEODISC|Piringan beralur|ta:.5 so:.4 sc:.5 f:.09 s:.9 scr:3 du:.5",
        "VCD MACRO|Kotak kompresi VCD|scr:0 so:.2 s:.95 c:1.05",
        "REAL BUFFERING|Streaming 56k|scr:0 px:150 s:.85 so:.15",
        "DIVX RIP|Rip film lama|scr:0 px:480 c:1.12 b:-.03",
        "YOUTUBE 240P|Unggahan awal|px:220 so:.2 c:1.05 s:.92 ch:.1",
        "SKYPE WEBCAM|Panggilan 2008|px:300 so:.3 b:.07 c:.92 t:-.05 bl:.35",
        "VIDEO CALL|Rapat daring|px:420 so:.22 s:.9 b:.05 ch:.08 fr:.3",
        "ENG NEWS|Kamera berita|s:1.14 c:1.1 sh:.7 sm:.45 t:.02",
        "VIDICON TUBE|Tabung dengan jejak|sm:.9 bl:.55 so:.25 s:.85 ab:.006 v:.35 sc:.2",
        "PLUMBICON|Tabung warna hangat|sm:.55 bl:.5 so:.18 s:1.15 t:.05 ha:.3 ab:.003",
        "SATICON|Tabung dingin lembut|sm:.6 so:.3 t:-.08 bl:.4 c:1.02 ab:.004 g:.08",
        "INTERLACE|Gigi sisir 60i|scr:1 sh:.3",
        "CRT MONITOR|Difilmkan dari tabung|scr:4 bl:.4 s:1.15",
        "STROBE EDGERTON|Kilat beku gerak|fl:1 c:1.4 b:-.06 sh:.7 s:1.1 v:.5",
        "VHS FANSUB|Salinan berkali-kali|ta:1 so:.55 s:1.25 sc:.55 ab:.012 g:.18 le:.1",
        "CAMRIP|Rekaman di bioskop|scr:2 so:.45 c:1.05 b:-.05 s:.85 ch:.15",
        "TELESYNC|Proyektor direkam|so:.3 c:1.12 s:.8 t:.04 we:.45 g:.12",
        "WORKPRINT|Salinan kerja mentah|s:.35 c:1.15 du:.8 we:.3 g:.16 t:.06",
        "SMPTE BARS|Bar warna siaran|scr:5 sc:.2",
        "BLUE SCREEN|Tidak ada sinyal|scr:6 sc:.35 so:.2",
        "TAPE DROPOUT|Pita rontok|scr:3 ta:.8 so:.3 sc:.4",
        "HEAD CLOG|Head mampet|scr:7 ta:1 sc:.6 s:.6 ab:.01",
        "STICKY SHED|Pita lengket|opt:19 ta:.9 so:.4 s:.75 f:.1 sc:.4",
        "CREASED TAPE|Pita terlipat|opt:15 ta:.9 sc:.45 so:.3 ab:.008",
        "STOP MOTION CLAY|Lilin malam hangat|s:1.3 c:1.12 t:.07 so:.1 g:.05 opt:4",
        "PIXILATION|Gerak patah 1960|s:.9 c:1.15 we:.5 g:.16 t:.04 du:.3",
        "ROTOSCOPE|Dilukis per frame|edge:1,1a1210,ffffff so:.2",
        "CEL ANIME|Gambar sel kartun|edge:1,120a1c,ffffff s:1.15 b:.03 bl:.2",
    },
    { // GENRE & SEJARAH SINEMA
        "FILM NOIR|Bayangan tajam|mo:1 c:1.55 b:-.06 v:.55 g:.12 cu:.4",
        "EXPRESSIONISM|Jerman 1920, sudut gelap|tone:000000,4a5a4a,eae6c8,.08,4,0 c:1.6 we:.3",
        "GIALLO|Merah hijau menyala|mx:1.35,-.15,-.1,0,-.2,1.05,.05,-.02,.05,-.1,1.15,0 s:1.4 c:1.25 le:.3 bl:.25 g:.12",
        "SPAGHETTI WESTERN|Padang jingga berdebu|t:.14 s:1.12 c:1.25 g:.15 du:.35 sr:.03,.01,-.03 v:.25",
        "SHAW BROTHERS|Wuxia warna studio|s:1.42 c:1.08 t:.05 so:.14 bl:.3 g:.09 i:.03",
        "MELIES COLOR|Film diwarnai tangan|s:.5 le:.8 we:.9 du:.8 c:1.15 t:.08 sr:0,.02,.05",
        "KINETOSCOPE|Edison 1894|tone:050403,5c4e38,e4d6b0,.25,4,0 we:1 du:1",
        "CINEMATOGRAPHE|Lumiere 1895|mo:1 we:1 du:.9 so:.25 c:1.2 v:.45 b:.04",
        "ZOETROPE|Silinder berputar bercelah|scr:1 tone:120a04,9a6a3a,f2dcae,.1,4,0",
        "PHENAKISTOSCOPE|Cakram berputar|opt:0 we:.8 tone:1c1008,a4784a,f4e4c0,.1,4,0",
        "PRAXINOSCOPE|Cermin berputar|opt:21 we:.6 s:.7 t:.09 v:.4",
        "FLIPBOOK|Buku gambar kibas|edge:0,26221e,f5f0e2 we:.5",
        "PEPPER GHOST|Hantu kaca transparan|ab:.01 so:.3 bl:.7 b:-.08 t:-.1 s:.7 v:.5",
        "HOLOGRAM FOIL|Kilau pelangi|opt:6 ab:.014 sc:.3 s:1.2 bl:.45 i:-.06",
        "MAGIC LANTERN|Slide kaca diproyeksikan|opt:17 t:.09 s:.8 so:.2 bl:.3 du:.4",
        "STEREO CARD|Kartu stereoskop|tone:2a1a0c,97714a,f0dfba,.1,3,0 opt:10",
        "CABINET CARD|Studio potret 1885|tone:241308,8d6844,eeddb8,.1,3,0 so:.12 be:.4",
        "CARTE DE VISITE|Kartu nama potret|tone:2e1c12,9c7a5c,f6ead2,.14,3,0 so:.2 f:.06",
        "PICTORIALISM|Lembut bak lukisan|so:.6 bl:.5 tone:2a2018,8f7c62,efe4cc,.16,2,0",
        "NEW TOPOGRAPHICS|Datar dan dingin|c:.94 s:.62 b:.04 t:-.02 f:.06 g:.07",
        "SNAPSHOT 60s|Foto keluarga lama|tone:2a1e16,9a8468,f4ecd8,.12,3,0 so:.18 fl:.4",
        "FOUND PHOTO|Ketemu di laci|c:.88 s:.6 t:.11 f:.17 g:.16 du:.8 so:.2 le:.2",
        "MUGSHOT|Flash datar kantor polisi|mo:1 fl:1 c:1.15 b:.02 g:.14 sh:.4",
        "PASSPORT BOOTH|Pas foto datar|fl:.8 b:.07 c:.95 s:.88 sh:.3 be:.3",
        "WEDDING 80s|Lembut berpendar|so:.3 bl:.85 t:.05 s:.95 be:.8 v:.3 ha:.25",
        "SCHOOL LASER|Potret latar laser|le:.6 opt:3 bl:.5 i:.06 s:1.15 be:.6",
        "GLAMOUR SHOTS|Glamor 1990|be:1 bl:.7 so:.22 s:1.18 t:.04 i:.05 opt:3",
        "YEARBOOK|Buku tahunan|be:.5 fl:.5 c:.96 s:.9 t:.06 f:.07 so:.12 g:.06 v:.3",
    }};

    static Preset[] merge(Preset[] base, Preset last) {
        java.util.ArrayList<Preset> all = new java.util.ArrayList<Preset>();
        java.util.HashSet<String> names = new java.util.HashSet<String>();
        for (Preset p : base) { all.add(p); names.add(p.name); }
        names.add(last.name);
        for (int g = 0; g < DATA.length; g++)
            for (String row : DATA[g]) {
                String[] r = row.split("\\|");
                if (!r[0].equals("SHARP J SH04") && !r[0].equals("NOKIA N95") && names.add(r[0]))
                    all.add(parse(CAT[g], GROUPS[g], r[0], r[1], r[2]));
            }
        Collection.add(all, names);
        RealTune.apply(all); // tes31: semua filter semirip asli, Hi8 dikecualikan di dalam
        all.add(last);
        return all.toArray(new Preset[0]);
    }

    private static float num(String s) { return Float.parseFloat(s); }

    private static void rgb(float[] k, int at, String hex) {
        int c = Integer.parseInt(hex, 16);
        k[at] = (c >> 16 & 255) / 255f;
        k[at + 1] = (c >> 8 & 255) / 255f;
        k[at + 2] = (c & 255) / 255f;
    }

    static Preset parse(int cat, String group, String name, String info, String recipe) {
        float[] v = {1, 1, 0, 0, 0, 0, .04f, .12f, 0, .05f, .15f, 0, 0, 0, 0};
        float[] e = new float[22];
        e[1] = 1.02f;
        float[] k = new float[16];
        int style = 0;
        final String keys = "c s b t i f g v ab bl sh so sc le mo";
        String[] vk = keys.split(" ");
        String[] ek = "cu ga - - - - - - ch fr sm ba fl ni ta ha px fe du we po be".split(" ");
        for (String token : recipe.split(" ")) {
            int cut = token.indexOf(':');
            String key = token.substring(0, cut);
            String[] val = token.substring(cut + 1).split(",");
            if (key.equals("st")) {
                // st:gaya[:angka shader...]
                String[] a = token.split(":");
                style = Integer.parseInt(a[1]);
                k = new float[16];
                if (a.length > 2) {
                    String[] x = a[2].split(",");
                    for (int n = 0; n < x.length; n++) k[n] = num(x[n]);
                }
            } else if (key.equals("sr") || key.equals("hl")) {
                for (int n = 0; n < 3; n++) e[(key.equals("sr") ? 2 : 5) + n] = num(val[n]);
            } else if (key.equals("tone")) {
                // gelap, tengah, terang, tekstur, tepi, khusus
                style = 21;
                rgb(k, 0, val[0]); rgb(k, 4, val[1]); rgb(k, 8, val[2]);
                k[3] = num(val[3]); k[7] = num(val[4]); k[11] = num(val[5]);
            } else if (key.equals("mx")) {
                if (style != 21) {
                    style = 22;
                    for (int n = 0; n < 12; n++) k[n] = num(val[n]);
                }
            } else if (key.equals("pal")) {
                style = 23;
                k[0] = num(val[0]); k[1] = num(val[1]);
                if (val.length > 2) { rgb(k, 4, val[2]); rgb(k, 8, val[3]); }
            } else if (key.equals("print")) {
                style = 24;
                k[0] = num(val[0]); k[1] = num(val[1]);
                rgb(k, 4, val[2]); rgb(k, 8, val[3]);
            } else if (key.equals("edge")) {
                style = 25;
                k[0] = num(val[0]);
                rgb(k, 4, val[1]); rgb(k, 8, val[2]);
            } else if (key.equals("opt") || key.equals("scr")) {
                // pewarnaan utama didahulukan; optik hanya dipakai kalau tidak ada gaya lain
                if (style == 0) {
                    style = key.equals("opt") ? 26 : 27;
                    k = new float[16];
                    k[0] = num(val[0]);
                }
            } else {
                boolean done = false;
                for (int n = 0; n < vk.length; n++) if (vk[n].equals(key)) { v[n] = num(val[0]); done = true; }
                for (int n = 0; n < ek.length && !done; n++) if (ek[n].equals(key)) { e[n] = num(val[0]); done = true; }
                if (!done) throw new IllegalArgumentException(name + ": " + token);
            }
        }
        Preset p = Preset.make(cat, group, name, info, v, e);
        p.style = style;
        p.fx = k;
        return p;
    }
}
