package com.mora.digcam;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.*;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.*;
import android.widget.*;
import java.util.*;

/** RAKIT TAPE CAM: meja rakit terpadu Advance Tape + Aksesoris Rig.
 *  Part diketuk untuk ganti varian/lepas, mur dikencangkan satu-satu di panel,
 *  diagnosis kecocokan nyata, Power membuka preview kamera HP nyata,
 *  REC merekam video asli MP4 ke Movies/MoraDigcam sambil menguras baterai/kaset rig. */
public class RakitGame extends Activity {
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { Haptic.activity(this, e); return super.dispatchTouchEvent(e); }
    // warna persis preview
    static final int BG = 0xFF17121F, CARD = 0xFF241E30, MEJA = 0xFF33261B, MEJA2 = 0xFF241A12;
    static final int INK = 0xFFF4EFFF, SUB = 0xFFB9AEC9, ORANGE = 0xFFFF7A1A, GREEN = 0xFF2EE66B;
    static final int PINK = 0xFFFF4FA3, RED = 0xFFE8263D, PCB = 0xFF0E6B34;

    static final String[] PART = {"Panel", "Mur", "Kaset", "Baterai", "Capture", "Kabel", "Lensa", "Mic",
        "Stiker", "microSD", "Lampu", "Grip", "Flash", "Support", "Monitor", "Field Rec"};
    static final String[][] VAR = {
        {"Neon ijo", "Pastel pink", "Smoke", "Karbon", "Bening", "Lepas"},
        {"Titanium Phillips", "Burnt Torx", "Pastel hex", "Emas flat", "Hitam", "Lepas"},
        {"MiniDV 60", "Hi8 90", "VHS-C 30", "Lepas"},
        {"NP-F970", "NP-F750", "NP-F550", "NP-FZ100", "Lepas"},
        {"FireWire", "PowerPlay", "EasyCAP", "Mini DVR", "Lepas"},
        {"FireWire 4pin", "TRRS", "RCA", "S-Video", "Lepas"},
        {"Fisheye", "Wide 0,6x", "Tele 2x", "Anamorphic", "Macro", "Lepas"},
        {"Shotgun XLR", "Lavalier", "Wireless", "Bawaan", "Lepas"},
        {"360 Bomb", "Lepas"},
        {"128GB V30", "256GB V60", "64GB U3", "32GB Class 4", "Lepas"},
        {"LED Panel", "LED Ring", "Lepas"},
        {"Grip + Strap", "Cage", "Lepas"},
        {"Flash Xenon", "Slave Flash", "Lepas"},
        {"Tripod", "Gimbal", "Monopod", "Lepas"},
        {"Atomos Ninja V", "Feelworld 6\"", "Lepas"},
        {"Zoom H6", "Tascam X6", "Lepas"}};
    static final String[][] SPEC = {
        {"akrilik transparan PCB terlihat", "akrilik pastel susu", "akrilik smoke gelap", "serat karbon anyaman", "akrilik bening jernih", "-"},
        {"titanium grade 5 anti karat", "titanium bakar pelangi Torx", "aluminium pastel hex", "kuningan lapis emas flat", "baja hitam matte", "-"},
        {"DVM60 SP 60 menit", "Metal MP 90 menit", "TC-30 PAL 30 menit", "-"},
        {"6600mAh 47,5Wh InfoLithium", "4400mAh 31,7Wh", "2000mAh 14,4Wh", "2280mAh 16,4Wh", "-"},
        {"DV converter IEEE1394", "LCD 2,4\" 2x18500 tapeless", "USB capture RCA kuning", "DVR H.264 microSD", "-"},
        {"DV 4pin ke 4pin", "3,5mm 4-conductor AV", "composite kuning/merah/putih", "mini-DIN 4pin luma/chroma", "-"},
        {"180 derajat f=1,8mm F2.8", "0,6x F2.0", "2,0x F2.8", "1,33x squeeze flare", "1:1 F2.8 jarak dekat", "-"},
        {"shotgun foam + XLR", "klip baju kabel 6m", "TX/RX 2,4GHz", "stereo bawaan bodi", "-"},
        {"12 paket x 30 die-cut", "-"},
        {"microSDXC V30 U3 A2", "microSDXC V60 U3 A2", "microSDXC U3 A1", "microSDHC Class 4 lambat", "-"},
        {"3200-5600K dimmer barn door", "ring diffuser makro", "-"},
        {"kulit jahitan + strap", "cage lubang 1/4\" top handle", "-"},
        {"GN60 TTL kepala miring", "slave S1 ikut kilat utama", "-"},
        {"fluid head pan bar", "3-axis motor roll/pitch/yaw", "kaki tunggal kunci putar", "-"},
        {"5\" ProRes SSD false color", "6\" 4K waveform tally", "-"},
        {"XY + 2 XLR phantom 48V", "AB/XY 32-bit float", "-"}};
    static final String[][] FUNGSI = {
        {"Menutup PCB, varian transparan memperlihatkan chip, kapasitor, gear, dan kaset di dalam bodi.", "Panel pastel menutup bodi dengan warna susu, PCB samar terlihat.", "Panel smoke meredam silau, isi bodi tetap terbayang.", "Panel karbon paling kuat dan ringan, anyaman serat terlihat.", "Panel bening paling jernih, semua isi bodi terlihat seperti kamera transparan.", "Panel dilepas, PCB terbuka dan kamera belum siap rekam."},
        {"Mengunci panel ke bodi, kepala Phillips, ulir titanium tidak karat.", "Mur titanium bakar warna pelangi, kepala Torx anti slek.", "Mur aluminium pastel ringan, kepala hex Allen.", "Mur lapis emas kepala flat klasik.", "Mur baja hitam menyatu bodi gelap.", "Tanpa mur panel tidak terkunci."},
        {"Kaset MiniDV standar VX2100, label, jendela reel, sekrup, tab proteksi.", "Kaset Hi8 metal particle, durasi lebih panjang.", "Kaset VHS-C besar, perlu adaptor di deck VHS.", "Tanpa kaset hanya bisa tapeless PowerPlay/Mini DVR + microSD."},
        {"Baterai terbesar, paling awet untuk rekam lama, kontak emas dan indikator LED.", "Baterai menengah seimbang berat dan awet.", "Baterai kecil ringan, cepat habis.", "Baterai mirrorless ringkas, perlu adaptor dudukan di rig ini.", "Tanpa baterai kamera mati."},
        {"Mengubah sinyal DV FireWire jadi file digital bersih tanpa kompresi analog.", "Merekam AV langsung ke microSD tanpa kaset, LCD pratinjau, dua sel 18500.", "Capture USB murah composite RCA, kualitas analog standar.", "DVR mandiri merekam H.264 ke microSD.", "Tanpa capture sinyal tidak sampai ke HP."},
        {"Kabel DV digital untuk FireWire converter.", "Kabel AV TRRS khusus PowerPlay, TRS biasa akan NO SIGNAL.", "Kabel composite video kuning + audio merah putih.", "S-Video memisah luma/chroma, lebih tajam dari RCA, audio terpisah.", "Tanpa kabel capture tidak terhubung."},
        {"Fisheye skate 180 derajat, barrel pendek kaca cembung.", "Wide converter memperluas sudut ruangan sempit.", "Tele converter mendekatkan subjek jauh, barrel panjang.", "Anamorphic squeeze sinema + flare horizontal biru.", "Macro 1:1 untuk detail benda kecil jarak dekat.", "Tanpa lensa gambar buram total."},
        {"Shotgun fokus suara depan, foam anti angin, kabel XLR ke field recorder.", "Lavalier dekat mulut, klip baju, suara dialog jelas.", "Wireless TX di subjek RX di kamera, bebas kabel.", "Mic stereo bawaan bodi, praktis tanpa aksesori.", "Tanpa mic video bisu."},
        {"Sticker bomb 360 desain die-cut menutup bodi, tidak menutupi lensa dan tombol.", "Bodi bersih tanpa stiker."},
        {"Kartu cepat cukup untuk PowerPlay dan 4K bitrate standar.", "Kartu tercepat untuk bitrate tinggi dan loop lama.", "Kartu menengah cukup untuk 1080p.", "Kartu lambat, drop frame di PowerPlay.", "Tanpa microSD DVR tidak bisa simpan."},
        {"Lampu panel diode + diffuser, suhu warna dan dimmer diatur.", "Ring light melingkar untuk makro dan wajah.", "Tanpa lampu tambahan."},
        {"Grip kulit jahitan dan strap tangan, pegangan mantap.", "Cage logam lubang sekrup untuk monitor, mic, dan handle atas.", "Pegang bodi langsung."},
        {"Flash xenon kuat untuk foto, kepala bisa dipantulkan ke langit-langit.", "Slave flash menyala mengikuti kilat utama.", "Tanpa flash, andalkan cahaya ruangan."},
        {"Tripod fluid head pan/tilt halus untuk video.", "Gimbal menstabilkan gerakan jalan.", "Monopod ringan untuk mobilitas.", "Handheld goyang natural."},
        {"Monitor perekam ProRes, false color, waveform, tally.", "Monitor 6 inci terang untuk fokus dan framing.", "Andalkan LCD flip kamera."},
        {"Field recorder XY + XLR phantom, WAV 24-bit/96kHz.", "Field recorder 32-bit float anti clipping.", "Audio direkam kamera langsung."}};
    static final int[][] HARGA_V = {
        {450, 420, 380, 650, 400, 0}, {180, 240, 150, 300, 120, 0}, {120, 140, 160, 0},
        {650, 500, 300, 550, 0}, {900, 1400, 250, 600, 0}, {150, 120, 80, 110, 0},
        {700, 550, 800, 1500, 650, 0}, {550, 250, 900, 0, 0}, {90, 0},
        {320, 650, 180, 60, 0}, {380, 300, 0}, {220, 480, 0}, {750, 400, 0},
        {850, 1600, 350, 0}, {3200, 1100, 0}, {2400, 2800, 0}}; // ribu
    static final int[][] BERAT_V = {
        {60, 58, 62, 45, 55, 0}, {12, 12, 9, 14, 13, 0}, {45, 55, 70, 0},
        {210, 150, 80, 85, 0}, {180, 160, 60, 90, 0}, {40, 30, 45, 40, 0},
        {160, 140, 220, 260, 180, 0}, {140, 25, 90, 0, 0}, {5, 0},
        {2, 2, 2, 2, 0}, {120, 150, 0}, {90, 240, 0}, {320, 180, 0},
        {1400, 650, 450, 0}, {360, 280, 0}, {280, 320, 0}}; // gram
    static final String[] MISI = {
        "Misi 1: VX2100 FireWire siap REC", "Misi 2: tapeless PowerPlay + microSD V30",
        "Misi 3: panel neon + mur burnt kencang 4", "Misi 4: rig ringan di bawah 900 gram siap REC",
        "Misi 5: budget hemat di bawah 3jt siap REC", "Misi 6: sticker bomb + mic shotgun siap REC",
        "Misi 7: EasyCAP + kabel RCA siap REC", "Misi 8: pastel pink + mur pastel siap REC"};


    // tes9: katalog aksesoris lengkap, varian baru disisipkan sebelum "Lepas"
    static { expandAll(); }
    private static String[] insS(String[] a, String[] add) {
        String[] out = new String[a.length + add.length];
        System.arraycopy(a, 0, out, 0, a.length - 1);
        System.arraycopy(add, 0, out, a.length - 1, add.length);
        out[out.length - 1] = a[a.length - 1];
        return out;
    }
    private static int[] insI(int[] a, int[] add) {
        int[] out = new int[a.length + add.length];
        System.arraycopy(a, 0, out, 0, a.length - 1);
        System.arraycopy(add, 0, out, a.length - 1, add.length);
        out[out.length - 1] = a[a.length - 1];
        return out;
    }
    private static void expand(int i, String[] nama, String[] spec) {
        VAR[i] = insS(VAR[i], nama);
        SPEC[i] = insS(SPEC[i], spec);
        String[] fn = new String[nama.length];
        int[] hg = new int[nama.length], br = new int[nama.length];
        for (int k = 0; k < nama.length; k++) {
            fn[k] = nama[k] + " terpasang di slot " + PART[i] + ": " + spec[k] + ".";
            hg[k] = 150 + ((i * 37 + k * 53) % 900);
            br[k] = 20 + ((i * 29 + k * 41) % 500);
        }
        FUNGSI[i] = insS(FUNGSI[i], fn);
        HARGA_V[i] = insI(HARGA_V[i], hg);
        BERAT_V[i] = insI(BERAT_V[i], br);
    }
    private static void expandAll() {
        expand(0, new String[]{"Pink neon", "Biru elektrik", "Ungu transparan", "Frosted putih", "Kayu", "Kulit", "Chrome", "Hologram", "Glow in dark"},
            new String[]{"akrilik pink neon PCB terlihat", "akrilik biru elektrik transparan", "akrilik ungu transparan", "akrilik frosted susu", "panel kayu serat asli", "panel kulit jahitan", "panel chrome cermin", "panel hologram warna geser", "panel menyala dalam gelap"});
        expand(1, new String[]{"Stainless", "Rose gold", "Tembaga", "Kuningan", "Neon", "Glow", "Akrilik bening"},
            new String[]{"baja stainless anti karat", "lapis rose gold", "tembaga murni", "kuningan klasik", "aluminium neon menyala", "mur glow in dark", "akrilik transparan ringan"});
        expand(2, new String[]{"Betacam SP", "Digital8", "Film Portra 400", "Film Tri-X", "SD 128GB", "CF 64GB", "Memory Stick", "Floppy 1,44MB"},
            new String[]{"kaset Betacam SP broadcast", "kaset Digital8 DV", "film 35mm warna kulit lembut 36exp", "film 35mm hitam putih grain", "kartu SDXC 128GB U3", "CompactFlash 64GB", "Memory Stick Sony lama", "floppy Mavica 1,44MB"});
        expand(3, new String[]{"LP-E6", "EN-EL15", "NP-W235", "V-Mount 98Wh", "Dummy USB-C", "Powerbank 20000", "AA Eneloop"},
            new String[]{"baterai Canon 2130mAh", "baterai Nikon 1900mAh", "baterai Fujifilm 2200mAh", "V-Mount besar butuh cage/plate", "dummy battery daya USB-C PD", "powerbank kabel ke dummy", "AA NiMH, bukan untuk camcorder ini"});
        expand(4, new String[]{"ClearClick", "EzCAP 159", "Diamond VC500", "Elgato Capture", "Canopus ADVC-110"},
            new String[]{"DVR mandiri microSD RCA", "USB capture S-Video stabil", "capture RCA/S-Video bersih", "capture analog premium", "konverter DV FireWire + analog"});
        expand(5, new String[]{"Component", "BNC coax", "HDMI", "USB-C", "SCART", "RF antena"},
            new String[]{"component YPbPr merah hijau biru", "coax 75 ohm BNC CCTV/Betacam", "HDMI digital kamera modern", "USB-C data/power", "SCART Eropa 21 pin", "RF coaxial antena TV lama"});
        expand(6, new String[]{"Prism", "Kaleidoscope", "Split diopter", "Tilt-shift", "Pinhole", "Toy lens", "C-mount CCTV", "Night vision", "Filter ND", "Filter CPL", "Pro-Mist", "Star filter"},
            new String[]{"prisma belah gambar", "kaleidoskop pola berulang", "dua fokus sekaligus", "miniatur tilt-shift", "lubang jarum lembut", "lensa mainan vignette", "lensa CCTV C-mount", "scope night vision IR", "ND redam cahaya", "polarizer hilangkan pantulan", "diffusion glow highlight", "bintang 4 sudut lampu"});
        expand(7, new String[]{"Field XY", "Condenser XLR", "Dynamic XLR", "USB mic"},
            new String[]{"kapsul XY field recorder", "kondensor butuh phantom 48V", "dinamik tanpa phantom", "mic USB-C digital"});
        expand(8, new String[]{"Skate 360", "JDM Racing", "Kawaii Pesut", "Hologram"},
            new String[]{"paket skate monster die-cut", "slap JDM katakana nomor balap", "pesut pink kawaii", "stiker hologram reflective"});
        expand(9, new String[]{"512GB V90", "1TB V30", "16GB Class10", "128GB Endurance"},
            new String[]{"microSDXC V90 tercepat", "microSDXC 1TB V30", "microSDHC 16GB Class 10", "endurance loop CCTV awet"});
        expand(10, new String[]{"IR illuminator", "UV blacklight", "Gel warna", "Video light", "Neon sign"},
            new String[]{"IR untuk night vision", "UV fluoresensi", "gel merah/biru/kuning", "lampu video kontinu", "neon sign dekorasi"});
        expand(11, new String[]{"Top handle", "Shoulder rig", "Hand strap kulit", "Cage kayu"},
            new String[]{"handle atas angkat rendah", "rig bahu sinema", "strap tangan kulit", "cage aksen kayu"});
        expand(12, new String[]{"LED flash", "Ring flash", "Studio strobe", "IR flash"},
            new String[]{"flash LED kontinu", "ring flash makro", "strobe studio besar", "flash inframerah malam"});
        expand(13, new String[]{"Gorillapod", "Slider 60cm", "Chest mount", "Helmet mount", "Suction cup"},
            new String[]{"kaki lentur lilit tiang", "slider geser menyamping", "mount dada POV", "mount helm POV", "suction cup kaca mobil"});
        expand(14, new String[]{"SmallHD", "EVF eksternal", "Loupe", "Monitor 7 inci"},
            new String[]{"monitor SmallHD terang", "viewfinder elektronik", "loupe pembesar LCD", "monitor 7 inci besar"});
        expand(15, new String[]{"Zoom H1n", "Zoom H5", "Tascam DR-40X", "Portacapture X6", "Sony PCM-D10", "MixPre-3 II"},
            new String[]{"XY ringkas tanpa XLR", "XY + 2 XLR phantom", "4 track XLR", "32-bit float 6 track", "DSD recorder premium", "Sound Devices 32-bit float"});
        // tes14: katalog merek dunia nyata makin banyak (logo cukup teks nama)
        expand(5, new String[]{"Monster RCA", "AudioQuest RCA", "Ugreen RCA braided", "Sony S-Video", "Canon FireWire 4pin", "Panasonic FireWire", "Rode SC7 TRRS", "Rode SC3 TRS", "Mogami XLR", "Canare XLR", "Belden BNC coax", "Anker USB-C", "Baseus USB-C", "Ugreen HDMI", "Monster HDMI", "AudioQuest HDMI", "Sony HDMI", "RCA pelangi braided", "TRRS coiled oranye", "Component Monster"},
            new String[]{"RCA composite Monster Cable braided", "RCA AudioQuest tembaga OFC", "RCA Ugreen anyaman pelangi", "S-Video Sony mini-DIN emas", "FireWire DV Canon 4pin", "FireWire Panasonic DV", "TRRS Rode SC7 untuk PowerPlay", "TRS Rode SC3, salah untuk PowerPlay", "XLR Mogami studio", "XLR Canare broadcast", "BNC coax Belden 75 ohm", "USB-C Anker PowerLine", "USB-C Baseus braided", "HDMI Ugreen 4K", "HDMI Monster Cable", "HDMI AudioQuest", "HDMI Sony premium", "RCA braided warna pelangi", "TRRS spiral coiled oranye", "Component Monster YPbPr"});
        expand(3, new String[]{"Sony NP-F570", "Canon LP-E6NH", "Canon LP-E17", "Nikon EN-EL15c", "Nikon EN-EL3e", "Fujifilm NP-W126S", "Panasonic DMW-BLK22", "Panasonic DMW-BLF19", "Leica BP-SCL6", "Olympus BLX-1", "Pentax D-LI90", "Ricoh DB-110", "GoPro Enduro", "DJI Osmo Battery", "Anker PowerCore 10000", "Xiaomi Power Bank 20000", "V-Mount 150Wh"},
            new String[]{"Sony NP-F570 2200mAh", "Canon LP-E6NH 2130mAh", "Canon LP-E17 1040mAh", "Nikon EN-EL15c 2280mAh", "Nikon EN-EL3e klasik", "Fujifilm NP-W126S 1260mAh", "Panasonic DMW-BLK22 2200mAh", "Panasonic DMW-BLF19 1860mAh", "Leica BP-SCL6 premium", "Olympus BLX-1 2280mAh", "Pentax D-LI90 1860mAh", "Ricoh DB-110 GR series", "GoPro Enduro dingin awet", "DJI Osmo battery handle", "powerbank Anker ke dummy", "powerbank Xiaomi 20000 ke dummy", "V-Mount 150Wh butuh cage/plate"});
        expand(7, new String[]{"Rode VideoMic", "Rode VideoMicro", "Deity D3 Pro", "Sennheiser MKE 400", "DJI Mic", "Rode Wireless GO II", "Sony ECM-B1M", "Shure MV88", "Audio-Technica AT2020", "Shure SM58", "Boya BY-M1", "Saramonic Blink 500", "Comica Vimo C", "Zoom H1n Mic"},
            new String[]{"shotgun Rode VideoMic Rycote", "shotgun kecil Rode VideoMicro", "shotgun Deity D3 Pro gain dial", "shotgun Sennheiser MKE 400", "wireless DJI Mic 2 TX", "wireless Rode GO II dual", "shotgun digital Sony ECM-B1M", "stereo Shure MV88 USB", "condenser XLR AT2020 butuh phantom", "dynamic XLR Shure SM58", "lavalier Boya BY-M1 klip", "wireless Saramonic Blink", "wireless Comica Vimo", "kapsul XY Zoom H1n"});
        expand(4, new String[]{"EzCAP 116", "EzCAP 284", "UCEC Capture", "MyGica EzGrabber2", "August VGB100", "StarTech SVID2USB23", "ION Video2PC", "DigitNow Mini DVR", "Rybozen DVR", "Grass Valley ADVC-700"},
            new String[]{"USB capture EzCAP 116 RCA/S-Video", "capture EzCAP 284 HDMI+analog", "USB capture UCEC RCA", "MyGica EzGrabber2 S-Video", "August VGB100 RCA", "StarTech S-Video tajam", "ION Video2PC RCA hum khas", "Mini DVR DigitNow tapeless microSD", "DVR Rybozen tapeless microSD", "konverter DV Grass Valley rack"});
        expand(6, new String[]{"Sony VCL-0637 Wide", "Canon WD-H43 Wide", "Raynox DCR-250 Macro", "Opteka Fisheye", "Century Fisheye", "Moment Anamorphic", "Tiffen Pro-Mist", "Hoya CPL"},
            new String[]{"wide converter Sony 0,6x", "wide Canon WD-H43", "macro Raynox snap-on", "fisheye Opteka 0,35x", "fisheye Century skate", "anamorphic Moment 1,33x", "filter diffusion Tiffen", "polarizer Hoya coating"});
        expand(12, new String[]{"Godox V1", "Yongnuo YN560", "Neewer LED Panel", "Aputure MC", "Godox SL60", "Profoto A10"},
            new String[]{"flash Godox V1 kepala bulat", "flash manual Yongnuo", "LED panel Neewer dimmer", "lampu RGB Aputure MC", "studio LED Godox SL60", "flash Profoto A10 premium"});
        expand(13, new String[]{"Manfrotto Tripod", "SmallRig Cage", "DJI RS 3 Mini", "DJI Osmo Mobile", "Joby GorillaPod", "Edelkrone Slider", "Peak Design Strap", "Benro Monopod"},
            new String[]{"tripod Manfrotto fluid head", "cage SmallRig lubang 1/4", "gimbal DJI RS 3 Mini", "gimbal HP DJI Osmo Mobile", "gorillapod Joby kaki lentur", "slider Edelkrone halus", "strap Peak Design cepat lepas", "monopod Benro karbon"});
        expand(14, new String[]{"Feelworld F6", "SmallHD Focus", "PortKeys Monitor", "Hollyland Mars", "Zacuto EVF", "Atomos Ninja V+"},
            new String[]{"monitor Feelworld F6 terang", "monitor SmallHD Focus", "monitor PortKeys kontrol kamera", "transmitter Hollyland Mars", "EVF Zacuto loupe", "Atomos Ninja V+ ProRes RAW"});
        expand(15, new String[]{"Zoom H4n Pro", "Zoom H6essential", "Tascam DR-05X", "Portacapture X8", "Olympus LS-P5", "MixPre-6 II"},
            new String[]{"Zoom H4n Pro XLR phantom", "Zoom 32-bit float 6 track", "Tascam DR-05X ringkas", "Portacapture X8 32-bit float", "Olympus LS-P5 saku", "Sound Devices MixPre-6 II"});
        expand(9, new String[]{"SanDisk Extreme Pro 256", "Samsung EVO Plus 128", "Lexar 1066x 128", "Kingston Canvas Go 128", "Kioxia Exceria 64", "PNY Elite 64", "V-Gen Turbo 32", "Generik 8GB Class 4"},
            new String[]{"microSD SanDisk V30 A2", "microSD Samsung EVO Plus U3", "microSD Lexar 1066x U3", "microSD Kingston Canvas Go", "microSD Kioxia Exceria U1", "microSD PNY Elite U1", "microSD V-Gen Turbo Class 10", "microSD generik Class 4 lambat"});
        expand(2, new String[]{"Sony DVM60 Premium", "Panasonic AY-DVM63", "JVC MiniDV", "Sony Hi8 MP", "Kodak Portra 160", "Kodak Gold 200", "Ilford HP5 Plus", "CineStill 800T"},
            new String[]{"MiniDV Sony Premium DVM60", "MiniDV Panasonic AY-DVM63", "MiniDV JVC 60 menit", "Hi8 Sony Metal MP 90", "film Kodak Portra 160 36exp", "film Kodak Gold 200 hangat", "film Ilford HP5 hitam putih", "film CineStill 800T halation"});
        expand(11, new String[]{"SmallRig Top Handle", "Peak Design Cuff", "Nitze Cage", "Wooden Grip", "Shoulder Pad", "Wrist Strap Kulit"},
            new String[]{"top handle SmallRig NATO", "cuff Peak Design magnet", "cage Nitze full", "grip kayu ukir", "bantalan bahu rig", "strap pergelangan kulit"});
        expand(10, new String[]{"Aputure MC RGB", "Neewer RGB Panel", "Godox LED1000", "Yongnuo YN360", "IR CCTV 850nm", "UV 365nm"},
            new String[]{"lampu RGB Aputure saku", "panel RGB Neewer", "LED studio Godox", "tongkat LED Yongnuo", "IR illuminator CCTV", "UV blacklight 365nm"});
        expand(8, new String[]{"Finish Glossy", "Finish Hologram", "Finish Chrome", "Finish Worn", "Finish Peeling", "Finish Menguning"},
            new String[]{"sticker bomb lapisan glossy", "sticker bomb hologram geser warna", "sticker bomb chrome cermin", "sticker bomb worn pudar gores", "sticker bomb peeling sudut lipat", "sticker bomb menguning vintage"});
        // tes33: aksesori GoPro/DJI append-only, indeks lama tidak bergeser
        expand(3, new String[]{"GoPro Hero4 Battery", "GoPro Hero5-7 Battery", "DJI Action Battery", "DJI Pocket Battery Handle", "DJI Mavic Flight Battery"},
            new String[]{"baterai Hero4 1160mAh", "baterai Hero5/6/7 1220mAh", "baterai Osmo Action 1770mAh", "battery handle Pocket", "Intelligent Flight Battery Mavic"});
        expand(6, new String[]{"GoPro Max Lens Mod", "GoPro ND Filter", "DJI Action ND Filter", "DJI Pocket Wide Lens"},
            new String[]{"Max Lens Mod ultra wide HyperSmooth", "ND GoPro untuk motion blur", "ND magnetik Osmo Action", "wide lens Pocket lebih lebar"});
        expand(7, new String[]{"GoPro Media Mod Mic", "DJI Mic Mini", "Wind Muff Action"},
            new String[]{"mic directional Media Mod + windscreen", "wireless DJI Mic Mini", "wind muff mic bawaan action cam"});
        expand(11, new String[]{"GoPro Protective Housing", "DJI Action Waterproof Case", "GoPro Media Mod", "DJI Pocket Charging Case", "GoPro Shorty Grip"},
            new String[]{"housing waterproof GoPro 60m", "case waterproof DJI Action 60m", "Media Mod mic + cold shoe + HDMI", "charging case Pocket", "grip pendek tripod GoPro"});
        expand(13, new String[]{"GoPro Chesty", "GoPro Helmet Front", "GoPro Suction Cup", "GoPro 3-Way Grip", "DJI Magnetic Mount", "DJI Pocket Mini Tripod", "GoPro Shorty Mount", "Drone shot"},
            new String[]{"chest mount POV GoPro", "helmet front mount GoPro", "suction cup GoPro mobil", "grip 3-way GoPro", "magnetic mount DJI Action", "mini tripod Pocket", "Shorty grip/tripod GoPro", "shot drone Mavic dari udara"});
    }

    private SharedPreferences p;
    private Kustom kz;
    private Preset camPreset;
    private TextView camSub;
    private final int[] sel = new int[PART.length];
    private int murKencang, misi, batt = 93, tape = 58, recSec;
    private boolean power, rec;
    private int animKind = -1; private long animStart;
    private void mulaiAnim(int kind) { animKind = kind; animStart = System.currentTimeMillis(); if (meja != null) meja.invalidate(); }
    private final Handler h = new Handler();
    private MejaView meja;
    private TextView diag, chipSinyal, chipBatt, chipTape, chipSkor, chipBudget, misiTv, vfOsd, aktifTv;
    private LinearLayout stepper;
    private int tabAktif;
    private int selectedPart = -1;
    private int dragPart = -1;
    private int sheetPart = -1;
    private LinearLayout sheetBox;
    private LinearLayout sheetList;
    private TextView sheetTitle;
    private EditText sheetSearch;
    private String sheetQuery = "";
    private int sheetFilter; // 0 semua, 1 cocok, 2 terpasang
    private final TextView[] sheetChips = new TextView[3];
    private float dragX, dragY;
    private final TextView[] tabBtn = new TextView[4];
    private final ScrollView[] tabPage = new ScrollView[4];
    private TextView misiDetail;
    private FrameLayout vfBox;
    private TextureView vfTex;
    private CameraDevice camDev;
    private CameraCaptureSession camSes;
    private HandlerThread camThread;
    private MediaRecorder recorder;
    private ParcelFileDescriptor recFd;
    private Uri recUri;
    private boolean recAsli;
    private boolean recStarted;
    private Runnable recStartLater;
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { if (rec) { berhentiRekamAsli(true); rec = false; } }
    };
    private boolean screenOffRegistered;

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private GradientDrawable rr(int fill, int stroke, float rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(rad));
        if (stroke != 0) g.setStroke(dp(1.5f), stroke);
        return g;
    }
    private TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private void toast(String s) { Msg.show(this, s); }
    private boolean lepas(int part) { return sel[part] == VAR[part].length - 1; }

    @Override protected void onCreate(Bundle b) {
        CrashLog.install(this);
        super.onCreate(b);
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        screenOffRegistered = true;
        p = getSharedPreferences("tes", MODE_PRIVATE);
        muatKamera();
        kz = Kustom.load(p, camPreset.name);
        load();
        // ===== UI rapi tes8: header, 3D besar, status 1 baris, tab, aksi tetap =====
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(10), dp(12), dp(10));
        frame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frame);

        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackground(rr(CARD, 0xFF3A3049, 20)); head.setPadding(dp(14), dp(8), dp(8), dp(8));
        LinearLayout ht = new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL);
        TextView back = tv("<  Rakit Tape Cam", 20, INK, true);
        back.setMinHeight(dp(44)); back.setGravity(Gravity.CENTER_VERTICAL);
        back.setOnClickListener(v -> finish());
        ht.addView(back);
        camSub = tv("", 12, SUB, false); camSub.setMaxLines(1);
        camSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ht.addView(camSub);
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        TextView rek = tv("Rekomendasi", 13, 0xFF1A0E04, true);
        rek.setGravity(Gravity.CENTER); rek.setMinHeight(dp(44));
        rek.setBackground(rr(ORANGE, 0, 16)); rek.setPadding(dp(14), dp(10), dp(14), dp(10));
        rek.setOnClickListener(v -> { rekomendasi(); refresh(); toast("Setup rekomendasi terpasang, kencangkan 4 mur di panel"); });
        head.addView(rek);
        root.addView(head);

        FrameLayout mejaBox = new FrameLayout(this);
        LinearLayout.LayoutParams mb = new LinearLayout.LayoutParams(-1, 0, 1.15f);
        mb.setMargins(0, dp(10), 0, 0); mejaBox.setLayoutParams(mb);
        meja = new MejaView(this);
        meja.setOnDragListener((v, ev) -> {
            switch (ev.getAction()) {
                case android.view.DragEvent.ACTION_DRAG_STARTED: return true;
                case android.view.DragEvent.ACTION_DRAG_LOCATION:
                    dragX = ev.getX(); dragY = ev.getY(); meja.invalidate(); return true;
                case android.view.DragEvent.ACTION_DROP: {
                    int part = ev.getClipData() != null && ev.getClipData().getItemCount() > 0
                        ? Integer.parseInt(String.valueOf(ev.getClipData().getItemAt(0).getText())) : dragPart;
                    dragPart = -1; selectedPart = -1;
                    if (part >= 0) bukaDaftarOpsi(part);
                    return true;
                }
                case android.view.DragEvent.ACTION_DRAG_ENDED:
                    dragPart = -1; selectedPart = -1; meja.invalidate(); return true;
                default: return true;
            }
        });
        mejaBox.addView(meja, new FrameLayout.LayoutParams(-1, -1));
        vfBox = new FrameLayout(this); vfBox.setVisibility(View.GONE);
        vfBox.setBackground(rr(0xFF000000, GREEN, 18));
        vfTex = new TextureView(this);
        vfBox.addView(vfTex, new FrameLayout.LayoutParams(-1, -1));
        vfOsd = tv("", 14, GREEN, true); vfOsd.setPadding(dp(12), dp(8), dp(12), dp(8));
        vfBox.addView(vfOsd, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));
        FrameLayout.LayoutParams vp = new FrameLayout.LayoutParams(-1, dp(200), Gravity.CENTER);
        vp.setMargins(dp(18), 0, dp(18), 0); vfBox.setLayoutParams(vp);
        mejaBox.addView(vfBox);
        root.addView(mejaBox);

        // chip status ringkas satu baris
        LinearLayout chips = new LinearLayout(this); chips.setPadding(0, dp(8), 0, 0);
        chipSinyal = chip(chips, GREEN); chipBatt = chip(chips, 0xFFFFC93C);
        chipTape = chip(chips, 0xFF7AC7FF); chipSkor = chip(chips, PINK); chipBudget = chip(chips, ORANGE);
        root.addView(chips);

        // diagnosis satu baris, ketuk untuk detail
        diag = tv("", 13, 0xFFBFFFD2, true);
        diag.setGravity(Gravity.CENTER_VERTICAL); diag.setPadding(dp(12), dp(8), dp(12), dp(8));
        diag.setMaxLines(2);
        diag.setMinHeight(dp(44));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.setMargins(0, dp(6), 0, 0); diag.setLayoutParams(dl);
        diag.setOnClickListener(v -> {
            java.util.List<String> m = masalah();
            Haptic.dialog(new android.app.AlertDialog.Builder(this).setTitle(m.isEmpty() ? "Siap Power" : "Diagnosis")
                .setMessage(m.isEmpty() ? "Semua part cocok. Kencangkan mur, Power, lalu REC."
                    : "\u2022 " + String.join("\n\u2022 ", m))
                .setPositiveButton("Tutup", null).show());
        });
        root.addView(diag);
        aktifTv = tv("", 11, 0xFFBFFFD2, true);
        aktifTv.setMaxLines(2);
        aktifTv.setPadding(dp(10), dp(6), dp(10), dp(6));
        aktifTv.setBackground(rr(0xFF12351F, GREEN, 14));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.setMargins(0, dp(6), 0, 0); aktifTv.setLayoutParams(al);
        root.addView(aktifTv);

        // tab bawah isi: Part / Kustom / Kamera / Misi
        LinearLayout tabBar = new LinearLayout(this); tabBar.setPadding(0, dp(8), 0, 0);
        String[] tabNama = {"Part", "Kustom", "Kamera", "Misi"};
        for (int i = 0; i < 4; i++) {
            final int ti = i;
            TextView tb = tv(tabNama[i], 14, INK, true);
            tb.setGravity(Gravity.CENTER); tb.setMinHeight(dp(48));
            tb.setOnClickListener(v -> pilihTab(ti));
            tabBtn[i] = tb;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(i == 0 ? 0 : dp(3), 0, i == 3 ? 0 : dp(3), 0);
            tabBar.addView(tb, lp);
        }
        root.addView(tabBar);

        FrameLayout tabBox = new FrameLayout(this);
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        tbLp.setMargins(0, dp(6), 0, 0); tabBox.setLayoutParams(tbLp);
        root.addView(tabBox);

        // --- tab Part ---
        LinearLayout partRoot = tabScroll(tabBox, 0);
        stepper = new LinearLayout(this);
        partRoot.addView(stepper);
        note(partRoot, "Advance Tape Setup + Aksesoris Rig sudah jadi satu di sini. Ketuk slot lingkaran atau kartu part sekali saja: daftar opsi merek langsung muncul, ketuk varian untuk pasang.");
        String[][] grup = {
            {"ADVANCE TAPE · Capture, Kabel, microSD", "4,5,9"},
            {"MEDIA & BATERAI", "2,3"},
            {"LENSA, MIC & FIELD RECORDER", "6,7,15"},
            {"LAMPU & FLASH", "10,12"},
            {"SUPPORT & MONITOR", "13,14"},
            {"BODI · Panel, Mur, Stiker, Grip", "0,1,8,11"}};
        for (String[] g : grup) {
            TextView gh = tv(g[0], 13, ORANGE, true);
            gh.setPadding(dp(4), dp(14), dp(4), dp(4));
            partRoot.addView(gh);
            String[] ids = g[1].split(",");
            for (int r = 0; r < ids.length; r += 2) {
                LinearLayout row = new LinearLayout(this);
                for (int c = 0; c < 2; c++) {
                    if (r + c >= ids.length) { row.addView(new View(this), cardLp()); continue; }
                    row.addView(partCard(Integer.parseInt(ids[r + c])), cardLp());
                }
                partRoot.addView(row);
            }
        }

        // --- tab Kustom ---
        LinearLayout kusRoot = tabScroll(tabBox, 1);
        kusRoot.addView(tv("Kustomisasi bodi", 17, INK, true));
        note(kusRoot, "Panel transparan, mur titanium/pastel, warna custom, stiker, strap, label, LED. Hasil tampil di 3D dan layar rekam.");
        kusRoot.addView(bigBtn("KUSTOMISASI (Tema/Bodi/Panel/Mur/Stiker/Label/Icon)", ORANGE, 0xFF1A0E04,
            v -> startActivity(new android.content.Intent(this, KustomBodi.class))));
        kusRoot.addView(tv("Satu rig terhubung", 15, INK, true));
        note(kusRoot, "Advance Tape Setup dan Aksesoris Rig sudah dilebur ke tab Part layar Rakit ini, satu RigState. Tidak ada layar terpisah lagi.");
        kusRoot.addView(bigBtn("Advance Tape: Capture / Kabel / microSD", CARD, INK,
            v -> { pilihTab(0); bukaDaftarOpsi(4); }));
        kusRoot.addView(bigBtn("Aksesoris Rig: Baterai / Mic / Support", CARD, INK,
            v -> { pilihTab(0); bukaDaftarOpsi(3); }));
        kusRoot.addView(tv("Sudut kamera 3D", 15, INK, true));
        LinearLayout sudut = new LinearLayout(this); sudut.setPadding(0, dp(6), 0, 0);
        String[] sudutNama = {"Depan", "Samping", "Belakang", "Atas"};
        float[][] sudutVal = {{1.35f, 0.22f}, {0.05f, 0.30f}, {-1.25f, 0.28f}, {0.55f, 1.02f}};
        for (int i = 0; i < sudutNama.length; i++) {
            final int si = i;
            sudut.addView(smallBtn(sudutNama[i], v -> meja.setAngle(sudutVal[si][0], sudutVal[si][1])), cardLp());
        }
        kusRoot.addView(sudut);
        note(kusRoot, "Seret kamera 3D untuk memutar, cubit untuk zoom.");

        // --- tab Kamera ---
        LinearLayout kamRoot = tabScroll(tabBox, 2);
        kamRoot.addView(tv("Jenis kamera", 17, INK, true));
        note(kamRoot, Preset.ALL.length + " kamera dari Rak Media. Kamera terpilih jadi bodi 3D, target kustomisasi, dan preset efek layar rekam.");
        kamRoot.addView(bigBtn("Pilih Kamera dari Daftar", CARD, INK,
            v -> startActivity(new android.content.Intent(this, KameraPilih.class))));

        // --- tab Misi ---
        LinearLayout misiRoot = tabScroll(tabBox, 3);
        misiTv = tv("", 16, 0xFFFFC27A, true); misiTv.setPadding(0, dp(4), 0, dp(4));
        misiRoot.addView(misiTv);
        misiDetail = tv("", 13, SUB, false); misiRoot.addView(misiDetail);
        LinearLayout mrow = new LinearLayout(this); mrow.setPadding(0, dp(8), 0, 0);
        mrow.addView(smallBtn("Ganti misi", v -> { misi = (misi + 1) % MISI.length; save(); refresh(); }), cardLp());
        mrow.addView(smallBtn("Simpan rakitan", v -> { saveSlot(); toast("Rakitan tersimpan"); }), cardLp());
        mrow.addView(smallBtn("Muat rakitan", v -> { if (loadSlot()) { refresh(); toast("Rakitan dimuat"); } else toast("Belum ada rakitan tersimpan"); }), cardLp());
        misiRoot.addView(mrow);
        note(misiRoot, "REC merekam video asli MP4 ke Movies/MoraDigcam. Selesai untuk rekam dengan efek preset dan kustomisasi ini di kamera utama.");

        pilihTab(0);

        // bar aksi utama selalu terlihat
        LinearLayout pr = new LinearLayout(this); pr.setPadding(0, dp(8), 0, 0);
        TextView pw = tv("Power", 16, 0xFF06280F, true); pw.setGravity(Gravity.CENTER);
        pw.setBackground(rr(0xFF3ED97A, 0, 18)); pw.setMinHeight(dp(54));
        pw.setPadding(0, dp(14), 0, dp(14));
        pw.setOnClickListener(v -> togglePower());
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1); p1.setMargins(0, 0, dp(4), 0);
        pr.addView(pw, p1);
        TextView rc = tv("\u25CF REC", 16, Color.WHITE, true); rc.setGravity(Gravity.CENTER);
        rc.setBackground(rr(RED, 0, 18)); rc.setMinHeight(dp(54));
        rc.setPadding(0, dp(14), 0, dp(14));
        rc.setOnClickListener(v -> toggleRec());
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1);
        p2.setMargins(dp(4), 0, dp(4), 0); pr.addView(rc, p2);
        TextView selesai = tv("Selesai \u2713 Rekam", 15, 0xFF06280F, true);
        selesai.setGravity(Gravity.CENTER); selesai.setMinHeight(dp(54));
        selesai.setBackground(rr(GREEN, 0, 18)); selesai.setPadding(dp(4), dp(14), dp(4), dp(14));
        selesai.setOnClickListener(v -> selesaiBalikRekam());
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, -2, 1.35f);
        p3.setMargins(dp(4), 0, 0, 0); pr.addView(selesai, p3);
        root.addView(pr);
        bangunSheet(frame);
        refresh();
        int rakitPart = getIntent() != null ? getIntent().getIntExtra("rakitPart", -1) : -1;
        if (rakitPart >= 0 && rakitPart < PART.length) {
            pilihTab(0);
            final int rp = rakitPart;
            h.postDelayed(() -> bukaDaftarOpsi(rp), 350);
        }
    }

    private LinearLayout tabScroll(FrameLayout box, int idx) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout inner = new LinearLayout(this); inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(2), dp(4), dp(2), dp(16));
        sv.addView(inner);
        box.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        tabPage[idx] = sv;
        return inner;
    }
    private void pilihTab(int idx) {
        tabAktif = idx;
        for (int i = 0; i < 4; i++) {
            if (tabPage[i] != null) tabPage[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            if (tabBtn[i] != null) {
                tabBtn[i].setBackground(rr(i == idx ? ORANGE : CARD, i == idx ? 0 : 0xFF3A3049, 16));
                tabBtn[i].setTextColor(i == idx ? 0xFF1A0E04 : INK);
            }
        }
    }
    private TextView bigBtn(String s, int fill, int ink, View.OnClickListener l) {
        TextView t = tv(s, 15, ink, true); t.setGravity(Gravity.CENTER);
        t.setBackground(rr(fill, fill == CARD ? ORANGE : 0, 18));
        t.setMinHeight(dp(52)); t.setPadding(dp(10), dp(14), dp(10), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(10)); t.setLayoutParams(lp);
        t.setOnClickListener(l); return t;
    }

    private void note(LinearLayout root, String s) {
        TextView t = tv(s, 12, SUB, false); t.setPadding(0, dp(2), 0, dp(6)); root.addView(t);
    }
    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3)); return lp;
    }
    private TextView chip(LinearLayout parent, int color) {
        TextView t = tv("", 10, color, true);
        t.setGravity(Gravity.CENTER); t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setBackground(rr(0xFF1E1828, color, 14)); t.setPadding(dp(2), dp(8), dp(2), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(2), 0, dp(2), 0); t.setLayoutParams(lp);
        parent.addView(t); return t;
    }
    private TextView smallBtn(String s, View.OnClickListener l) {
        TextView t = tv(s, 13, INK, true); t.setGravity(Gravity.CENTER);
        t.setBackground(rr(CARD, 0xFF3A3049, 16)); t.setMinHeight(dp(48)); t.setPadding(dp(6), dp(12), dp(6), dp(12));
        t.setOnClickListener(l); return t;
    }
    private boolean partCocok(int i) {
        if (lepas(i)) return false;
        switch (i) {
            case 0: return true;
            case 1: return murKencang == 4;
            case 2: return mediaCocok();
            case 3: return sel[3] != 10 && (sel[3] != 7 || sel[11] == 1);
            case 4: return kabelCocok();
            case 5: return kabelCocok();
            case 7: return sel[7] != 5 || !lepas(15);
            case 6: return true;
            case 9: return sel[9] != 3;
            default: return true;
        }
    }
    private String hargaStr(int i) {
        return lepas(i) ? "Rp0" : "Rp" + HARGA_V[i][sel[i]] + "rb";
    }
    private View partCard(final int i) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rr(CARD, 0xFF4A3F5E, 18)); card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setTag(i);
        PartThumb thumb = new PartThumb(i);
        thumb.setTag("thumb");
        card.addView(thumb, new LinearLayout.LayoutParams(-1, dp(124)));
        TextView name = tv("", 13, INK, true); name.setTag("name"); name.setPadding(0, dp(6), 0, 0);
        card.addView(name);
        TextView spec = tv("", 11, SUB, false); spec.setMaxLines(2); spec.setEllipsize(android.text.TextUtils.TruncateAt.END); spec.setTag("spec");
        card.addView(spec);
        TextView meta = tv("", 11, 0xFFFFC27A, true); meta.setTag("meta");
        card.addView(meta);
        TextView status = tv("", 11, GREEN, true); status.setMaxLines(1); status.setTag("status");
        card.addView(status);
        TextView info = tv("\u24D8 INFO DETAIL", 11, 0xFF7AC7FF, true);
        info.setGravity(Gravity.CENTER); info.setBackground(rr(0xFF1E1828, 0xFF4A3F5E, 12));
        info.setPadding(0, dp(10), 0, dp(10)); info.setMinHeight(dp(44));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.setMargins(0, dp(6), 0, 0); info.setLayoutParams(il);
        info.setOnClickListener(v -> bukaDaftarOpsi(i));
        card.addView(info);
        card.setOnClickListener(v -> bukaDaftarOpsi(i));
        card.setOnLongClickListener(v -> {
            selectedPart = i; dragPart = i;
            android.content.ClipData clip = android.content.ClipData.newPlainText("part", String.valueOf(i));
            v.startDragAndDrop(clip, new View.DragShadowBuilder(v), i, 0);
            meja.invalidate();
            return true;
        });
        return card;
    }
    class PartThumb extends View {
        private final int part;
        private final int varOverride;
        PartThumb(int part) { this(part, -1); }
        PartThumb(int part, int varOverride) { super(RakitGame.this); this.part = part; this.varOverride = varOverride; }
        private final Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override protected void onDraw(Canvas c) {
            int v = varOverride >= 0 ? Math.min(varOverride, VAR[part].length - 2)
                : Math.min(sel[part], VAR[part].length - 2);
            PartArt.draw(c, part, v, 0, 0, getWidth(), getHeight());
            if (varOverride < 0 && lepas(part)) {
                pp.setColor(0xAA0B0B10); c.drawRect(0, 0, getWidth(), getHeight(), pp);
                pp.setColor(0xFFFF8A8A); pp.setTextSize(dp(13)); pp.setTypeface(Typeface.DEFAULT_BOLD);
                pp.setTextAlign(Paint.Align.CENTER);
                c.drawText("LEPAS", getWidth() / 2f, getHeight() / 2f + dp(5), pp);
            }
        }
    }
    private void detailPart(final int i) {
        int var = Math.min(sel[i], VAR[i].length - 2);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(6));
        PartThumb big = new PartThumb(i);
        box.addView(big, new LinearLayout.LayoutParams(-1, dp(220)));
        TextView t = tv(PART[i] + " \u00B7 " + (lepas(i) ? "lepas" : VAR[i][sel[i]]), 18, INK, true);
        t.setPadding(0, dp(10), 0, dp(2)); box.addView(t);
        box.addView(tv("Spesifikasi: " + SPEC[i][var], 13, SUB, false));
        box.addView(tv("Harga " + hargaStr(i) + " \u00B7 Berat "
            + (lepas(i) ? 0 : BERAT_V[i][sel[i]]) + " gram \u00B7 "
            + (lepas(i) ? "belum terpasang" : partCocok(i) ? "cocok, terpasang" : "terpasang, cek diagnosis"),
            13, 0xFFFFC27A, true));
        TextView f = tv(FUNGSI[i][lepas(i) ? VAR[i].length - 1 : sel[i]], 13, INK, false);
        f.setPadding(0, dp(6), 0, dp(4)); box.addView(f);
        StringBuilder vb = new StringBuilder("Pilihan: ");
        for (int v2 = 0; v2 < VAR[i].length; v2++)
            vb.append(v2 == sel[i] ? "[" + VAR[i][v2] + "] " : VAR[i][v2] + " \u00B7 ");
        box.addView(tv(vb.toString(), 11, SUB, false));
        Haptic.dialog(new android.app.AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Pasang/Ganti di slot", (d, w2) -> pasangPart(i))
            .setNeutralButton(lepas(i) ? "Pasang" : "Lepas", (d, w2) -> {
                if (lepas(i)) pasangPart(i); else lepasPart(i);
            })
            .setNegativeButton("Tutup", null)
            .show());
    }


    // ------------------------------------------------ daftar opsi sekali ketuk (tes11)
    /** Bottom sheet non-modal: meja 3D tetap bisa diketuk, slot lain
     *  mengganti daftar. Tidak ada lock selectedPart sesudah memilih. */
    private void bangunSheet(FrameLayout frame) {
        sheetBox = new LinearLayout(this); sheetBox.setOrientation(LinearLayout.VERTICAL);
        sheetBox.setBackground(rr(0xFF1E1828, ORANGE, 22));
        sheetBox.setPadding(dp(12), dp(10), dp(12), dp(10));
        sheetBox.setElevation(dp(16));
        sheetBox.setVisibility(View.GONE);
        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        sheetTitle = tv("", 18, INK, true);
        head.addView(sheetTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView tutup = tv("Tutup \u2715", 13, 0xFF1A0E04, true);
        tutup.setGravity(Gravity.CENTER); tutup.setMinHeight(dp(44));
        tutup.setBackground(rr(ORANGE, 0, 14)); tutup.setPadding(dp(14), dp(10), dp(14), dp(10));
        tutup.setOnClickListener(v -> tutupDaftarOpsi());
        head.addView(tutup);
        sheetBox.addView(head);
        sheetSearch = new EditText(this);
        sheetSearch.setHint("Cari varian / spesifikasi...");
        sheetSearch.setHintTextColor(SUB); sheetSearch.setTextColor(INK); sheetSearch.setTextSize(14);
        sheetSearch.setSingleLine(true); sheetSearch.setMinHeight(dp(48));
        sheetSearch.setBackground(rr(CARD, 0xFF4A3F5E, 14));
        sheetSearch.setPadding(dp(14), dp(8), dp(14), dp(8));
        sheetSearch.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) {
                sheetQuery = a.toString().trim().toLowerCase(Locale.US);
                if (sheetPart >= 0) isiDaftarOpsi(sheetPart);
            }
            public void afterTextChanged(android.text.Editable a) {}
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(0, dp(8), 0, dp(6)); sheetSearch.setLayoutParams(slp);
        sheetBox.addView(sheetSearch);
        LinearLayout chips = new LinearLayout(this);
        String[] chipNama = {"Semua", "\u2713 Cocok", "Terpasang"};
        for (int ci = 0; ci < 3; ci++) {
            final int cix = ci;
            TextView ch = tv(chipNama[ci], 12, INK, true);
            ch.setGravity(Gravity.CENTER); ch.setMinHeight(dp(44));
            ch.setPadding(dp(10), dp(8), dp(10), dp(8));
            ch.setOnClickListener(v -> { sheetFilter = cix; gayaChipSheet(); if (sheetPart >= 0) isiDaftarOpsi(sheetPart); });
            sheetChips[ci] = ch;
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
            clp.setMargins(dp(3), 0, dp(3), dp(6)); ch.setLayoutParams(clp);
            chips.addView(ch);
        }
        sheetBox.addView(chips);
        gayaChipSheet();
        ScrollView sv = new ScrollView(this);
        sheetList = new LinearLayout(this); sheetList.setOrientation(LinearLayout.VERTICAL);
        sv.addView(sheetList);
        sheetBox.addView(sv, new LinearLayout.LayoutParams(-1, dp(392)));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(8), 0, dp(8), dp(8));
        frame.addView(sheetBox, lp);
    }
    private boolean varianCocok(int i, int v) {
        if (v == VAR[i].length - 1) return false;
        int old = sel[i];
        sel[i] = v;
        boolean ok = partCocok(i);
        sel[i] = old;
        return ok;
    }
    private void gayaChipSheet() {
        for (int ci = 0; ci < 3; ci++) if (sheetChips[ci] != null) {
            boolean on = sheetFilter == ci;
            sheetChips[ci].setBackground(rr(on ? ORANGE : CARD, on ? 0 : 0xFF4A3F5E, 14));
            sheetChips[ci].setTextColor(on ? 0xFF1A0E04 : INK);
        }
    }
    private void bukaDaftarOpsi(int i) {
        boolean baru = sheetPart != i;
        sheetPart = i;
        selectedPart = i;
        dragPart = -1;
        if (baru) { sheetQuery = ""; sheetFilter = 0; gayaChipSheet();
            if (sheetSearch != null) sheetSearch.setText(""); }
        isiDaftarOpsi(i);
        if (baru) { // animasi naik halus
            sheetBox.setTranslationY(dp(60)); sheetBox.setAlpha(0f);
            sheetBox.animate().translationY(0).alpha(1f).setDuration(220).start();
        }
    }
    private void isiDaftarOpsi(int i) {
        sheetTitle.setText("Pilih " + PART[i] + " \u00B7 sekarang: "
            + (lepas(i) ? "lepas" : VAR[i][sel[i]]));
        sheetList.removeAllViews();
        for (int v = 0; v < VAR[i].length; v++) {
            final int vv = v;
            boolean isLepasRow = v == VAR[i].length - 1;
            boolean terpasang = sel[i] == v;
            if (sheetFilter == 1 && (isLepasRow || !varianCocok(i, v))) continue;
            if (sheetFilter == 2 && !terpasang) continue;
            if (!sheetQuery.isEmpty()) {
                String hay = (VAR[i][v] + " " + (isLepasRow ? "lepas kosongkan" : SPEC[i][v])).toLowerCase(Locale.US);
                if (!hay.contains(sheetQuery)) continue;
            }
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(rr(terpasang ? 0xFF12351F : CARD, terpasang ? GREEN : 0xFF4A3F5E, 16));
            row.setPadding(dp(8), dp(6), dp(10), dp(6));
            row.setMinimumHeight(dp(88));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.setMargins(0, dp(3), 0, dp(3)); row.setLayoutParams(rlp);
            if (!isLepasRow) {
                PartThumb th = new PartThumb(i, v);
                row.addView(th, new LinearLayout.LayoutParams(dp(128), dp(88)));
            }
            LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(10), 0, 0, 0);
            tx.addView(tv(isLepasRow ? "Lepas " + PART[i] : VAR[i][v], 14, INK, true));
            tx.addView(tv(isLepasRow ? "kosongkan slot " + PART[i]
                : SPEC[i][v] + " \u00B7 Rp" + HARGA_V[i][v] + "rb \u00B7 " + BERAT_V[i][v] + "g",
                11, SUB, false));
            String st = terpasang ? "\u2713 TERPASANG"
                : isLepasRow ? "ketuk untuk lepas"
                : varianCocok(i, v) ? "\u2713 cocok, ketuk untuk pasang" : "ketuk untuk pasang, cek diagnosis";
            TextView stv = tv(st, 11, terpasang || varianCocok(i, v) ? GREEN : 0xFFFFC93C, true);
            tx.addView(stv);
            row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(x -> {
                if (isLepasRow) lepasPart(i); else pasangVarian(i, vv);
                tutupDaftarOpsi();
            });
            sheetList.addView(row);
        }
        if (sheetList.getChildCount() == 0) {
            TextView kosong = tv("Tidak ada varian cocok dengan pencarian/filter ini.", 13, SUB, false);
            kosong.setGravity(Gravity.CENTER); kosong.setPadding(dp(12), dp(24), dp(12), dp(24));
            sheetList.addView(kosong);
        }
        if (i == 1 && sheetFilter == 0 && sheetQuery.isEmpty()) {
            TextView kenc = tv("Kencangkan mur (" + murKencang + "/4)", 14, 0xFF06280F, true);
            kenc.setGravity(Gravity.CENTER); kenc.setMinHeight(dp(48));
            kenc.setBackground(rr(GREEN, 0, 16)); kenc.setPadding(0, dp(12), 0, dp(12));
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(-1, -2);
            klp.setMargins(0, dp(6), 0, dp(2)); kenc.setLayoutParams(klp);
            kenc.setOnClickListener(x -> {
                if (lepas(0) || lepas(1)) { Haptic.error(this); toast("Pasang panel dan mur dulu"); }
                else if (murKencang < 4) { murKencang++; Haptic.snap(this); mulaiAnim(1); save(); refresh(); bukaDaftarOpsi(1); }
                else toast("Semua mur sudah kencang");
            });
            sheetList.addView(kenc);
        }
        sheetBox.setVisibility(View.VISIBLE);
        sheetBox.bringToFront();
        refresh();
    }
    private void tutupDaftarOpsi() {
        sheetPart = -1;
        selectedPart = -1;
        dragPart = -1;
        if (sheetBox != null) sheetBox.setVisibility(View.GONE);
        refresh();
    }
    /** Pasang varian persis dari daftar, urutan panel/mur masuk akal. */
    /** Putar kamera ke sudut part ini terlihat jelas sesudah dipasang. */
    private void sudutPart(int i) {
        if (meja == null) return;
        float[][] a = {{0.05f,0.30f},{0.05f,0.30f},{0.05f,0.30f},{-1.25f,0.28f},
            {0.55f,0.32f},{0.55f,0.32f},{1.35f,0.22f},{0.55f,0.75f},
            {0.05f,0.30f},{0.55f,0.32f},{0.55f,0.75f},{0.05f,0.30f},
            {0.55f,0.75f},{0.55f,0.32f},{0.55f,0.32f},{0.55f,0.32f}};
        meja.setAngle(a[i][0], a[i][1]);
    }
    private void pasangVarian(int i, int v) {
        if ((i == 2 || i == 3) && !lepas(0) && murKencang == 4) {
            murKencang = 0;
            toast("Mur dilonggarkan, panel dibuka untuk pasang " + PART[i].toLowerCase(Locale.US));
        }
        sel[i] = v;
        if (i == 1) murKencang = 0;
        selectedPart = -1; dragPart = -1;
        sudutPart(i);
        mulaiAnim(i);
        if (meja != null) {
            Haptic.snap(meja);
            meja.playSoundEffect(SoundEffectConstants.CLICK);
        }
        if (i == 4) toast(VAR[i][v] + " terpasang, sekarang colok kabel yang cocok");
        else if (i == 5 && kabelCocok()) toast("Kabel klik, capture menyala, sinyal masuk");
        else if (i == 5) toast("Kabel tercolok tapi tidak cocok dengan capture, cek diagnosis");
        else if (i == 0) toast("Panel terpasang, kencangkan 4 mur di panel");
        else toast(VAR[i][v] + " snap terpasang di slot " + PART[i]);
        save(); refresh();
    }
    @Override public void onBackPressed() {
        if (sheetPart >= 0) { tutupDaftarOpsi(); return; }
        super.onBackPressed();
    }

    // ------------------------------------------------ logika
    /** Pasang/ganti part dengan urutan masuk akal + snap + klik/getar. */
    private void pasangPart(int i) {
        if ((i == 2 || i == 3) && !lepas(0) && murKencang == 4) {
            murKencang = 0;
            toast("Mur dilonggarkan, panel dibuka untuk pasang " + PART[i].toLowerCase(Locale.US));
        }
        boolean wasLepas = lepas(i);
        sel[i] = wasLepas ? 0 : (sel[i] + 1) % VAR[i].length;
        if (i == 1) murKencang = 0;
        selectedPart = -1; dragPart = -1;
        sudutPart(i);
        mulaiAnim(i);
        if (meja != null) {
            Haptic.snap(meja);
            meja.playSoundEffect(SoundEffectConstants.CLICK);
        }
        if (lepas(i)) toast(PART[i] + " dilepas dari slot");
        else if (i == 4) toast(VAR[i][sel[i]] + " terpasang, sekarang colok kabel yang cocok");
        else if (i == 5 && kabelCocok()) toast("Kabel klik, capture menyala, sinyal masuk");
        else if (i == 5) toast("Kabel tercolok tapi tidak cocok dengan capture, cek diagnosis");
        else if (i == 0) toast("Panel terpasang, kencangkan 4 mur di panel");
        else toast(VAR[i][sel[i]] + " snap terpasang di slot " + PART[i]);
        save(); refresh();
    }
    private void lepasPart(int i) {
        sel[i] = VAR[i].length - 1;
        selectedPart = -1; dragPart = -1;
        if (i == 1) murKencang = 0;
        mulaiAnim(i);
        if (meja != null) {
            Haptic.snap(meja);
            meja.playSoundEffect(SoundEffectConstants.CLICK);
        }
        toast(PART[i] + " dilepas");
        save(); refresh();
    }
    private boolean captureTapeless() {
        if (lepas(4)) return false;
        String n = VAR[4][sel[4]];
        return n.contains("PowerPlay") || n.contains("Mini DVR") || n.contains("ClearClick")
            || n.contains("DigitNow") || n.contains("Rybozen");
    }
    private boolean kabelCocok() {
        if (lepas(4) || lepas(5)) return false;
        String cap = VAR[4][sel[4]], kab = VAR[5][sel[5]];
        if (cap.contains("PowerPlay")) return kab.contains("TRRS");
        if (cap.equals("FireWire") || cap.contains("Canopus") || cap.contains("Grass Valley"))
            return kab.contains("FireWire") || (cap.contains("Canopus") && (kab.contains("RCA") || kab.contains("S-Video")));
        if (kab.contains("TRS") && !kab.contains("TRRS")) return false;
        return kab.contains("RCA") || kab.contains("S-Video") || kab.contains("Component")
            || kab.contains("HDMI") || kab.contains("BNC");
    }
    private String kabelButuh() {
        if (lepas(4)) return "capture dulu";
        switch (sel[4]) {
            case 0: return "FireWire 4pin";
            case 1: return "TRRS";
            case 8: return "FireWire/RCA/S-Video";
            default: return "RCA/S-Video/Component";
        }
    }
    private boolean mediaCocok() {
        if (lepas(2)) return false;
        String mn = VAR[2][sel[2]];
        int mk0 = MediaKind.of(camPreset);
        if (mn.contains("Portra") || mn.contains("Gold") || mn.contains("HP5") || mn.contains("CineStill"))
            return mk0 == MediaKind.FILM || mk0 == MediaKind.REEL || mk0 == MediaKind.INSTANT;
        if (mn.contains("DVM") || mn.contains("AY-DVM") || mn.equals("JVC MiniDV"))
            return MediaKind.format(camPreset).contains("MiniDV") || MediaKind.format(camPreset).contains("DV");
        if (mn.contains("Hi8 MP")) return MediaKind.format(camPreset).contains("Hi8");
        int mk = MediaKind.of(camPreset);
        String fmt = MediaKind.format(camPreset);
        switch (mk) {
            case MediaKind.TAPE:
                if (fmt.contains("Hi8")) return sel[2] == 1 || sel[2] == 4;
                if (fmt.contains("VHS-C")) return sel[2] == 2;
                if (fmt.contains("Beta")) return sel[2] == 3;
                if (fmt.contains("Digital8")) return sel[2] == 4 || sel[2] == 1;
                if (fmt.contains("VHS")) return sel[2] == 2;
                return sel[2] == 0;
            case MediaKind.FILM: case MediaKind.REEL: case MediaKind.INSTANT: case MediaKind.DISP:
                return sel[2] == 5 || sel[2] == 6;
            case MediaKind.CARD: case MediaKind.CAMERA: case MediaKind.PHONE:
                return sel[2] >= 7 && sel[2] <= 10;
            default: return true;
        }
    }

    private int idxVar(int part, String name) {
        for (int i = 0; i < VAR[part].length - 1; i++) if (VAR[part][i].equals(name)) return i;
        return VAR[part].length - 1;
    }
    private boolean actionPreset() { return camPreset.shape >= 9 && camPreset.shape <= 12; }
    private List<String> masalah() {
        List<String> m = new ArrayList<>();
        if (actionPreset()) {
            if (lepas(3)) m.add("baterai belum dipasang, " + camPreset.name + " mati");
            else {
                String b = VAR[3][sel[3]];
                boolean okBatt = b.contains("Dummy") || b.contains("Powerbank") || b.contains("Power Bank")
                        || (camPreset.brand.equalsIgnoreCase("GOPRO") && b.contains("GoPro"))
                        || (camPreset.brand.equalsIgnoreCase("DJI") && b.contains("DJI"));
                if (!okBatt) m.add("baterai salah merek untuk " + camPreset.name + ": sekarang " + b);
            }
            if (lepas(9)) m.add("microSD belum dipasang, action cam tidak bisa simpan video");
            else if (VAR[9][sel[9]].contains("Class 4") || VAR[9][sel[9]].contains("Generik"))
                m.add("microSD terlalu lambat untuk video action cam, pakai V30 ke atas");
            return m;
        }
        if (lepas(3)) m.add("baterai belum dipasang, kamera mati");
        if (lepas(0)) m.add("panel lepas, PCB terbuka");
        else if (lepas(1)) m.add("mur belum dipasang");
        else if (murKencang < 4) m.add("mur panel baru kencang " + murKencang + "/4, ketuk mur di panel");
        boolean tapeless = captureTapeless() && !lepas(9);
        if (lepas(2) && !tapeless) m.add("media belum masuk (atau PowerPlay/Mini DVR/ClearClick + microSD untuk tapeless)");
        else if (!lepas(2) && !mediaCocok()) m.add("media salah untuk " + camPreset.name + ": butuh "
            + MediaKind.format(camPreset) + ", sekarang " + VAR[2][sel[2]]);
        if (sel[3] == 10) m.add("baterai AA Eneloop tidak cocok dudukan kamera ini");
        if (!lepas(3) && VAR[3][sel[3]].contains("V-Mount") && sel[11] != 1
                && !VAR[11][sel[11]].contains("Cage"))
            m.add("V-Mount butuh Cage/plate, pasang Grip Cage dulu");
        if (!lepas(7) && (VAR[7][sel[7]].contains("Condenser") || VAR[7][sel[7]].contains("AT2020"))
                && lepas(15)) m.add("mic condenser XLR butuh phantom dari Field Recorder");
        if (lepas(4)) m.add("capture belum dipasang");
        else if (lepas(5)) m.add("kabel belum dicolok");
        else {
            if (!kabelCocok()) m.add("kabel salah: " + VAR[4][sel[4]] + " butuh kabel "
                + kabelButuh() + ", sekarang " + VAR[5][sel[5]]);
        }
        if (captureTapeless() && !lepas(9) && VAR[9][sel[9]].contains("Class 4"))
            m.add("microSD Class 4 terlalu lambat untuk DVR, drop frame");
        if (lepas(6)) m.add("lensa lepas, gambar buram total");
        return m;
    }
    private int skor() {
        int s = 1000 - masalah().size() * 140;
        if (!lepas(7)) s += 40; if (!lepas(8)) s += 30; if (murKencang == 4) s += 60;
        return Math.max(0, s);
    }
    private int budget() { int s = 0; for (int i = 0; i < PART.length; i++) if (!lepas(i)) s += HARGA_V[i][sel[i]]; return s; }
    private int berat() { int s = 620; for (int i = 0; i < PART.length; i++) if (!lepas(i)) s += BERAT_V[i][sel[i]]; return s; }
    private boolean misiSelesai() {
        boolean ok = masalah().isEmpty();
        switch (misi) {
            case 0: return ok && sel[4] == 0;
            case 1: return ok && sel[4] == 1 && sel[9] == 0 && lepas(2);
            case 2: return ok && sel[0] == 0 && sel[1] == 1 && murKencang == 4;
            case 3: return ok && berat() < 900;
            case 4: return ok && budget() < 3000;
            case 5: return ok && !lepas(8) && sel[7] == 0;
            case 6: return ok && sel[4] == 2 && sel[5] == 2;
            default: return ok && sel[0] == 1 && sel[1] == 2;
        }
    }
    private String ringkas() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PART.length; i++) if (!lepas(i)) sb.append(VAR[i][sel[i]]).append(" · ");
        return sb.toString();
    }
    private void rekomendasi() {
        if (actionPreset()) {
            for (int i = 0; i < PART.length; i++) sel[i] = VAR[i].length - 1;
            sel[0] = 0; sel[1] = 0; murKencang = 4;
            String n = camPreset.name;
            sel[3] = idxVar(3, n.contains("HERO 4") ? "GoPro Hero4 Battery"
                    : n.contains("HERO 5") || n.contains("HERO 7") ? "GoPro Hero5-7 Battery"
                    : n.contains("OSMO ACTION") ? "DJI Action Battery"
                    : n.contains("POCKET") ? "DJI Pocket Battery Handle"
                    : n.contains("MAVIC") ? "DJI Mavic Flight Battery"
                    : camPreset.brand.equalsIgnoreCase("DJI") ? "DJI Osmo Battery" : "GoPro Enduro");
            sel[7] = idxVar(7, "Wind Muff Action");
            sel[9] = idxVar(9, "SanDisk Extreme Pro 256");
            sel[11] = idxVar(11, camPreset.brand.equalsIgnoreCase("DJI") && camPreset.shape == 9
                    ? "DJI Action Waterproof Case" : camPreset.shape == 9 || camPreset.shape == 12
                    ? "GoPro Protective Housing" : n.contains("POCKET") ? "DJI Pocket Charging Case" : "Lepas");
            sel[13] = idxVar(13, camPreset.shape == 11 ? "Drone shot"
                    : n.contains("MOBILE") ? "DJI Osmo Mobile"
                    : camPreset.shape == 10 ? "DJI Pocket Mini Tripod"
                    : camPreset.brand.equalsIgnoreCase("DJI") ? "DJI Magnetic Mount" : "GoPro Chesty");
            batt = 93; tape = 58; mulaiAnim(0); save(); refresh();
            return;
        }
        int[] rec = new int[PART.length];
        for (int i = 12; i < PART.length; i++) rec[i] = VAR[i].length - 1; // flash/support/monitor/fieldrec opsional
        System.arraycopy(rec, 0, sel, 0, rec.length);
        murKencang = 0; batt = 93; tape = 58; mulaiAnim(0); save();
    }

    private void muatKamera() {
        String nama = Kustom.kameraTerpilih(p, getSharedPreferences("mora", MODE_PRIVATE));
        camPreset = Preset.ALL[Preset.index(nama, Preset.index("VX2100", 0))];
    }
    /** Selesai rakit/kustomisasi: balik menu utama rekam, hasil terpasang. */
    private void bukaGear(int tab) {
        save();
        android.content.Intent i = new android.content.Intent(this, MainActivity.class);
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
        i.putExtra("openGear", tab);
        startActivity(i);
        finish();
    }
    private void selesaiBalikRekam() {
        save();
        if (kz != null) kz.save(p, camPreset.name);
        SharedPreferences mora = getSharedPreferences("mora", MODE_PRIVATE);
        int inten = mora.getInt("inten2", 70);
        if (inten < 60 || inten > 75) inten = 70;
        mora.edit().putString("presetName", camPreset.name).putBoolean("inserted", true)
            .putInt("inten2", inten).putBoolean("dariKustom", true).apply();
        p.edit().putString("rakitPreset", camPreset.name).apply();
        android.content.Intent i = new android.content.Intent(this, MainActivity.class);
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
    private void refresh() {
        List<String> m = masalah();
        boolean ok = m.isEmpty();
        chipSinyal.setText(ok ? "SINYAL \u2713" : "NO SIGNAL");
        chipBatt.setText("BATT " + batt + "%");
        chipTape.setText("TAPE " + tape + "m");
        chipSkor.setText("SKOR " + skor());
        chipBudget.setText(String.format(Locale.US, "%.1fJT", budget() / 1000f));
        diag.setText(ok ? "\u2713 Semua part cocok, siap Power"
            : "\u26A0 " + m.get(0) + (m.size() > 1 ? "  (+" + (m.size() - 1) + " lagi, ketuk detail)" : "  (ketuk detail)"));
        diag.setTextColor(ok ? 0xFFBFFFD2 : 0xFFFFD2D2);
        if (aktifTv != null) {
            StringBuilder ab = new StringBuilder("TERPASANG: ");
            int nAktif = 0;
            for (int i = 0; i < PART.length; i++) if (!lepas(i)) {
                if (nAktif++ > 0) ab.append(" \u00B7 ");
                ab.append(PART[i]).append(' ').append(VAR[i][sel[i]]);
            }
            aktifTv.setText(nAktif == 0 ? "TERPASANG: belum ada part" : ab.toString());
        }
        diag.setBackground(rr(ok ? 0xFF12351F : 0xFF3A1420, ok ? GREEN : RED, 18));
        if (camSub != null) camSub.setText(camPreset.name + " \u00B7 " + MediaKind.format(camPreset));
        misiTv.setText(MISI[misi] + (misiSelesai() ? "  \u2713 SELESAI" : ""));
        if (misiDetail != null) misiDetail.setText("Skor " + skor() + " \u00B7 Budget Rp" + budget() + "rb \u00B7 Berat " + berat() + "g\n" + ringkas());
        // stepper slot
        stepper.removeAllViews();
        String[] steps = {"KASET", "BATERAI", "CAPTURE", "KABEL"};
        boolean[] stepOk = {mediaCocok() || (captureTapeless() && !lepas(9)), !lepas(3), !lepas(4), kabelCocok()};
        for (int i = 0; i < steps.length; i++) {
            TextView t = tv(steps[i], 12, stepOk[i] ? GREEN : 0xFFFF8A8A, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(rr(0xFF1E1828, stepOk[i] ? GREEN : RED, 18));
            t.setPadding(0, dp(8), 0, dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(3), 0, dp(3), 0); t.setLayoutParams(lp);
            stepper.addView(t);
        }
        // nama kartu part
        View root = getWindow().getDecorView();
        updateCards(root);
        meja.invalidate();
        updateOsd();
    }
    private void updateCards(View v) {
        if (v.getTag() instanceof Integer) {
            int i = (Integer) v.getTag();
            TextView name = v.findViewWithTag("name");
            if (name != null) name.setText(lepas(i) ? PART[i] + " lepas" : VAR[i][sel[i]]);
            TextView spec = v.findViewWithTag("spec");
            if (spec != null) spec.setText(SPEC[i][Math.min(sel[i], VAR[i].length - 2)]);
            TextView meta = v.findViewWithTag("meta");
            if (meta != null) meta.setText(hargaStr(i) + " \u00B7 "
                + (lepas(i) ? 0 : BERAT_V[i][sel[i]]) + "g");
            TextView status = v.findViewWithTag("status");
            if (status != null) {
                status.setText(lepas(i) ? "LEPAS" : partCocok(i) ? "\u2713 TERPASANG COCOK" : "TERPASANG, CEK DIAGNOSIS");
                status.setTextColor(lepas(i) ? 0xFFFF8A8A : partCocok(i) ? GREEN : 0xFFFFC93C);
            }
            View thumb = v.findViewWithTag("thumb");
            if (thumb != null) thumb.invalidate();
            v.setAlpha(lepas(i) ? .72f : 1f);
            v.setBackground(rr(CARD, i == selectedPart ? ORANGE : 0xFF4A3F5E, 18));
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) updateCards(g.getChildAt(i));
        }
    }
    private void updateOsd() {
        if (!power) return;
        vfOsd.setText((rec ? "\u25CF REC " + String.format(Locale.US, "%02d:%02d", recSec / 60, recSec % 60)
            : "STBY") + "  BATERAI " + batt + "%  SISA " + tape + " MIN"
            + (masalah().isEmpty() ? "" : "\nNO SIGNAL"));
        vfOsd.setTextColor(rec ? 0xFFFF5A5A : GREEN);
    }

    // ------------------------------------------------ power/rec + kamera nyata
    private void togglePower() {
        if (!power && lepas(3)) { { Haptic.error(this); toast("Tidak nyala: baterai belum dipasang"); }; return; }
        power = !power;
        if (power) { vfBox.setVisibility(View.VISIBLE); startCam(); }
        else { if (rec) berhentiRekamAsli(); rec = false; vfBox.setVisibility(View.GONE); stopCam(); }
        refresh();
    }
    private void toggleRec() {
        if (!power) { { Haptic.error(this); toast("Power dulu"); }; return; }
        if (!masalah().isEmpty()) { Haptic.error(this); toast("NO SIGNAL: " + masalah().get(0)); return; }
        rec = !rec;
        if (rec) {
            if (!mulaiRekamAsli()) { rec = false; refresh(); return; }
            Runnable tick = new Runnable() { public void run() {
                if (!rec) return;
                recSec++;
                if (recSec % 5 == 0) { if (tape > 0) tape--; if (batt > 0) batt--; save(); }
                if (tape <= 0 || batt <= 0) {
                    berhentiRekamAsli();
                    rec = false; toast("Berhenti aman, kaset/baterai habis, video tersimpan"); refresh(); return;
                }
                refresh(); h.postDelayed(this, 1000);
            }};
            h.postDelayed(tick, 1000);
        } else { berhentiRekamAsli(); toast("Video tersimpan ke Movies/MoraDigcam (" + recSec + " detik)"); }
        refresh();
    }
    private void startCam() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 7);
            vfOsd.setText("Izin kamera dibutuhkan untuk viewfinder nyata");
            return;
        }
        if (vfTex.isAvailable()) openCam();
        else vfTex.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int ht) { openCam(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int ht) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
    }
    private void openCam() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            for (String c : cm.getCameraIdList()) {
                Integer f = cm.getCameraCharacteristics(c).get(CameraCharacteristics.LENS_FACING);
                if (f != null && f == CameraCharacteristics.LENS_FACING_BACK) { id = c; break; }
            }
            camThread = new HandlerThread("rakit-cam"); camThread.start();
            Handler ch = new Handler(camThread.getLooper());
            cm.openCamera(id, new CameraDevice.StateCallback() {
                public void onOpened(CameraDevice d) {
                    camDev = d;
                    try {
                        SurfaceTexture st = vfTex.getSurfaceTexture();
                        if (st == null) return;
                        st.setDefaultBufferSize(1280, 720);
                        Surface surf = new Surface(st);
                        java.util.List<Surface> targets = new java.util.ArrayList<>();
                        targets.add(surf);
                        if (recorder != null) targets.add(recorder.getSurface());
                        d.createCaptureSession(targets,
                            new CameraCaptureSession.StateCallback() {
                                public void onConfigured(CameraCaptureSession s) {
                                    camSes = s;
                                    try {
                                        CaptureRequest.Builder rb = d.createCaptureRequest(
                                            recorder != null ? CameraDevice.TEMPLATE_RECORD : CameraDevice.TEMPLATE_PREVIEW);
                                        rb.addTarget(surf);
                                        if (recorder != null) rb.addTarget(recorder.getSurface());
                                        s.setRepeatingRequest(rb.build(), null, ch);
                                    } catch (Exception ignored) {}
                                }
                                public void onConfigureFailed(CameraCaptureSession s) {}
                            }, ch);
                    } catch (Exception ignored) {}
                }
                public void onDisconnected(CameraDevice d) { d.close(); }
                public void onError(CameraDevice d, int e) { d.close(); }
            }, ch);
        } catch (Exception e) { vfOsd.setText("Kamera gagal dibuka: " + e.getMessage()); }
    }
    /** REC video asli: MediaRecorder 1280x720 H.264 + AAC ke Movies/MoraDigcam. */
    private boolean mulaiRekamAsli() {
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Video.Media.DISPLAY_NAME, "MoraDigcam-Rakit-" + System.currentTimeMillis() + ".mp4");
            cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            if (Build.VERSION.SDK_INT >= 29)
                cv.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MoraDigcam");
            recUri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
            if (recUri == null) { toast("Gagal buat file video"); return false; }
            recFd = getContentResolver().openFileDescriptor(recUri, "w");
            recorder = new MediaRecorder();
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setOutputFile(recFd.getFileDescriptor());
            recorder.setVideoEncodingBitRate(12000000);
            recorder.setVideoFrameRate(30);
            recorder.setVideoSize(1280, 720);
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                recorder.setAudioEncodingBitRate(128000);
                recorder.setAudioSamplingRate(44100);
            }
            recorder.setOrientationHint(90);
            recorder.prepare();
            recAsli = true;
            // sesi kamera dibuat ulang dengan surface recorder, lalu start
            stopCam();
            startCam();
            recStarted = false;
            recStartLater = new Runnable() { public void run() {
                try { if (recorder != null && rec) { recorder.start(); recStarted = true; } }
                catch (Exception e) { toast("REC gagal mulai: " + e.getMessage()); }
            }};
            h.postDelayed(recStartLater, 700);
            recSec = 0;
            return true;
        } catch (Exception e) {
            toast("REC gagal: " + e.getMessage());
            berhentiRekamAsli();
            return false;
        }
    }
    private void berhentiRekamAsli() { berhentiRekamAsli(false); }
    /** Sinkron + idempoten; emergency (layar mati/power) getar + pesan tersimpan. */
    private void berhentiRekamAsli(boolean emergency) {
        if (recStartLater != null) { h.removeCallbacks(recStartLater); recStartLater = null; }
        boolean ok = recStarted;
        if (recorder != null) {
            if (recStarted) { try { recorder.stop(); } catch (Exception e) { ok = false; } }
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
        if (recFd != null) { try { recFd.close(); } catch (Exception ignored) {} recFd = null; }
        if (recUri != null) {
            if (ok) {
                if (emergency) {
                    getSharedPreferences("mora", MODE_PRIVATE).edit().putString("savedRecMsg",
                        "Rekaman Rakit berhenti dan tersimpan " + recSec + " detik: Movies/MoraDigcam").commit();
                    try {
                        Haptic.powerStop(this);
                    } catch (Exception ignored) {}
                }
            } else {
                try { getContentResolver().delete(recUri, null, null); } catch (Exception ignored) {}
            }
            recUri = null;
        }
        recStarted = false;
        if (recAsli && power && !emergency) { stopCam(); startCam(); }
        recAsli = false;
    }
    private void stopCam() {
        try { if (camSes != null) camSes.close(); } catch (Exception ignored) {}
        try { if (camDev != null) camDev.close(); } catch (Exception ignored) {}
        camSes = null; camDev = null;
        if (camThread != null) { camThread.quitSafely(); camThread = null; }
    }
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 7 && power && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) startCam();
    }
    @Override protected void onResume() {
        super.onResume(); muatKamera();
        Ui.fast(this);
        kz = Kustom.load(p, camPreset.name);
        int[] bt = RigState.migrate(this, camPreset.name, sel);
        batt = bt[0]; tape = bt[1];
        if (meja != null) refresh();
        String savedMsg = getSharedPreferences("mora", MODE_PRIVATE).getString("savedRecMsg", "");
        if (!savedMsg.isEmpty()) {
            getSharedPreferences("mora", MODE_PRIVATE).edit().remove("savedRecMsg").apply();
            toast(savedMsg);
        }
    }
    @Override protected void onPause() { if (rec) berhentiRekamAsli(true); rec = false; stopCam(); super.onPause(); }
    @Override protected void onDestroy() { if (screenOffRegistered) { try { unregisterReceiver(screenOff); } catch (Exception ignored) {} screenOffRegistered = false; } h.removeCallbacksAndMessages(null); stopCam(); super.onDestroy(); }

    // ------------------------------------------------ state
    private void save() {
        StringBuilder sb = new StringBuilder();
        for (int v : sel) sb.append(v).append(",");
        p.edit().putString("rakitSel", sb.toString()).putInt("rakitV", 9).putInt("rakitMur", murKencang)
            .putInt("rakitMisi", misi).apply();
        RigState.pushRakit(this, camPreset.name, sel, batt, tape);
        kz = Kustom.load(p, camPreset.name); // panel/mur/stiker baru langsung tampil, bukan state basi
    }
    private static final int[] OLD_LEN = {6, 6, 4, 5, 5, 5, 6, 5, 2, 5, 3, 3, 3, 4, 3, 3};
    private void migrasiSel() {
        if (p.getInt("rakitV", 0) >= 9) return;
        for (int i = 0; i < sel.length; i++)
            if (sel[i] == OLD_LEN[i] - 1) sel[i] = VAR[i].length - 1;
    }
    private void load() {
        String s = p.getString("rakitSel", "");
        if (!s.isEmpty()) {
            String[] a = s.split(",");
            for (int i = 0; i < Math.min(a.length, sel.length); i++)
                try { sel[i] = Math.min(Integer.parseInt(a[i]), VAR[i].length - 1); } catch (Exception ignored) {}
        }
        if (s.isEmpty() || s.split(",").length < PART.length)
            for (int i = 12; i < PART.length; i++) sel[i] = VAR[i].length - 1;
        migrasiSel();
        int[] bt = RigState.migrate(this, camPreset.name, sel);
        batt = bt[0]; tape = bt[1];
        murKencang = p.getInt("rakitMur", 0);
        misi = p.getInt("rakitMisi", 0) % MISI.length;
    }
    private void saveSlot() {
        StringBuilder sb = new StringBuilder();
        for (int v : sel) sb.append(v).append(",");
        p.edit().putString("rakitSlot", sb.toString()).putInt("rakitSlotMur", murKencang).apply();
    }
    private boolean loadSlot() {
        String s = p.getString("rakitSlot", "");
        if (s.isEmpty()) return false;
        String[] a = s.split(",");
        for (int i = 0; i < Math.min(a.length, sel.length); i++)
            try { sel[i] = Math.min(Integer.parseInt(a[i]), VAR[i].length - 1); } catch (Exception ignored) {}
        murKencang = p.getInt("rakitSlotMur", 0); migrasiSel(); save(); return true;
    }

    // ------------------------------------------------ meja 3D prosedural seperti kamera asli
    /** Keluarga bodi 3D dari nama preset + MediaKind, untuk semua kamera. */
    static String keluarga(String cn, int mk) {
        if (cn.contains("MAX 360")) return "ACTION360";
        if (cn.contains("MAVIC")) return "DRONE";
        if (cn.contains("POCKET") || cn.contains("OSMO MOBILE")) return "GIMBAL";
        if (cn.startsWith("GOPRO") || cn.contains("OSMO ACTION")) return "ACTION";
        if (cn.contains("BETACAM") || cn.contains("BROADCAST") || cn.contains("IKEGAMI")) return "BETACAM";
        if (cn.contains("VX1000") || cn.contains("VX2100") || cn.contains("DVX") || cn.contains("CANON XL")) return "VX";
        if (cn.contains("VHS-C") || cn.contains("JVC VHS")) return "VHSC";
        if (cn.contains("HI8") || cn.contains("TRV")) return "HI8";
        if (cn.startsWith("CCTV") || cn.contains("PISTOL")) return "CCTV";
        if (cn.contains("LEICA M") || cn.contains("CONTAX") || cn.contains("RANGEFINDER")) return "RANGEFINDER";
        if (cn.contains("AE-1") || cn.contains("FM2") || cn.contains("K1000") || cn.contains("EOS")
                || cn.contains("NIKON D") || cn.contains("HASSEL") || cn.contains("MAMIYA")) return "SLR";
        if (cn.contains("IXUS") || cn.contains("COOLPIX") || cn.contains("CYBER") || cn.contains("MJU")
                || cn.contains("YASHICA") || cn.contains("CCD")) return "POINTSHOOT";
        if (mk == MediaKind.PHONE) return "HP";
        if (mk == MediaKind.INSTANT || mk == MediaKind.DISP) return "INSTANT";
        if (mk == MediaKind.REEL) return "CINE";
        if (mk == MediaKind.TUBE) return "EKSPERIMEN";
        if (mk == MediaKind.TAPE) return "CAMCORDER";
        if (mk == MediaKind.FILM) return "SLR";
        return "POINTSHOOT";
    }

    // Model camcorder dari box 3D terproyeksi perspektif + face shading,
    // tanpa dependency baru. Seret = putar yaw/pitch, cubit = zoom, ketuk mur = kencangkan.
    class MejaView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float yaw = 0.55f, pitch = 0.32f, zoom = 1f;
        private float tYaw = 0.55f, tPitch = 0.32f, tZoom = 1f;
        private float lastX, lastY, downX, downY, pinchD;
        private float velYaw, velPitch; private long lastMoveT;
        private float lcdT; // 0 LCD tertutup, 1 flip terbuka (animasi halus)
        private long downT;
        private float scalePx = 100f, cxS, cyS, modelSX = 1f, modelSY = 1f;
        private final float[][] screwScr = new float[4][2];
        private final float[][] slotScr = new float[16][2];
        private final float[][] SLOT3 = {
            {0.62f, 0f, 0.82f}, {-0.02f, 0.40f, 0.84f}, {0.66f, -0.02f, 0.76f}, {1.68f, 0f, 0.50f},
            {0, 0, 0}, {1.45f, -0.35f, 0.50f}, {-1.72f, 0.05f, 0.40f}, {-1.05f, 1.02f, 0.30f},
            {-0.90f, -0.35f, 0.70f}, {0, 0, 0}, {0.30f, 1.22f, 0.30f}, {0.55f, -0.52f, 0.74f},
            {0.95f, 1.35f, 0.30f}, {-1.20f, -0.85f, 0.35f}, {-1.15f, 0.85f, 0.60f}, {1.55f, -0.85f, 0.35f}};
        private final List<Face> faces = new ArrayList<>();
        private final List<Face> facePool = new ArrayList<>();
        private int faceUsed;
        private final float[][] scratch = new float[96][4];
        private int scratchIdx;
        private Shader mejaShader, floorShader;
        private float shaderW = -1, shaderH = -1;
        private final Path path = new Path();

        MejaView(android.content.Context c) { super(c); }

        void setAngle(float y, float pch) { tYaw = y; tPitch = pch; velYaw = velPitch = 0; invalidate(); }

        private class Face {
            float[][] pts; float depth; int color; boolean stroke;
        }

        // proyeksi: rotasi yaw (sumbu Y) lalu pitch (sumbu X), perspektif ringan
        private float[] proj(float x, float y, float z) {
            float[] out = scratch[scratchIdx];
            scratchIdx = (scratchIdx + 1) % scratch.length;
            return projInto(out, x, y, z);
        }
        private float[] projInto(float[] out, float x, float y, float z) {
            x *= modelSX; y *= modelSY;
            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
            float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            float x1 = x * cy + z * sy;
            float z1 = -x * sy + z * cy;
            float y2 = y * cp - z1 * sp;
            float z2 = y * sp + z1 * cp;
            float sc = scalePx / (1f + z2 * 0.07f);
            out[0] = cxS + x1 * sc; out[1] = cyS - y2 * sc; out[2] = z2; out[3] = sc;
            return out;
        }
        private int shade(int col, float nx, float ny, float nz) {
            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
            float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            float x1 = nx * cy + nz * sy;
            float z1 = -nx * sy + nz * cy;
            float y2 = ny * cp - z1 * sp;
            float z2 = ny * sp + z1 * cp;
            // pencahayaan 3 titik: key hangat kiri-atas, fill dingin kanan, rim belakang
            float key = Math.max(0f, x1 * -0.35f + y2 * 0.75f + z2 * 0.55f);
            float fill = Math.max(0f, x1 * 0.70f + y2 * 0.15f + z2 * 0.45f);
            float rim = Math.max(0f, -z2) * Math.max(0f, y2);
            float f = 0.30f + 0.78f * key + 0.24f * fill + 0.38f * rim;
            // AO: permukaan menghadap bawah lebih gelap; specular halus di atas
            float ao = ny < -0.5f ? 0.55f : 1f;
            float spec = Math.max(0f, y2) * Math.max(0f, z2) * 26f;
            int a = Color.alpha(col);
            // key hangat (R naik), fill dingin (B naik): warna cahaya terasa
            return Color.argb(a,
                Math.min(255, (int) (Color.red(col) * f * ao * (1f + 0.10f * key) + spec)),
                Math.min(255, (int) (Color.green(col) * f * ao + spec * 0.9f)),
                Math.min(255, (int) (Color.blue(col) * f * ao * (1f + 0.12f * fill) + spec)));
        }
        private void quad(float[][] v, float nx, float ny, float nz, int col) {
            Face f;
            if (faceUsed < facePool.size()) f = facePool.get(faceUsed);
            else { f = new Face(); f.pts = new float[4][4]; facePool.add(f); }
            faceUsed++;
            float d = 0;
            for (int i = 0; i < 4; i++) { projInto(f.pts[i], v[i][0], v[i][1], v[i][2]); d += f.pts[i][2]; }
            f.depth = d / 4f;
            f.color = shade(col, nx, ny, nz);
            f.stroke = true;
            faces.add(f);
        }
        // box dengan bevel: sisi atas menyempit + highlight tepi, permukaan bertingkat
        private void bevelBox(float cx, float cy, float cz, float sx, float sy, float sz, int col) {
            box(cx, cy, cz, sx, sy, sz, col);
            float x0 = cx - sx / 2, x1 = cx + sx / 2, y1 = cy + sy / 2;
            float z0 = cz - sz / 2, z1 = cz + sz / 2, b = 0.07f;
            int hi = Color.argb(Color.alpha(col),
                Math.min(255, Color.red(col) + 42), Math.min(255, Color.green(col) + 42),
                Math.min(255, Color.blue(col) + 42));
            quad(new float[][]{{x0,y1-b,z1},{x1,y1-b,z1},{x1-b,y1,z1-b},{x0+b,y1,z1-b}}, 0, 0.6f, 0.8f, hi);
            quad(new float[][]{{x0,y1,z1-b},{x1,y1,z1-b},{x1,y1,z0+b},{x0,y1,z0+b}}, 0, 1, 0, hi);
            quad(new float[][]{{x0+b,y1,z0+b},{x1-b,y1,z0+b},{x1,y1-b,z0},{x0,y1-b,z0}}, 0, 0.6f, -0.8f, col);
            // bevel vertikal sudut depan/belakang: siluet tidak kotak tajam
            float y0 = cy - sy / 2;
            quad(new float[][]{{x0,y0+b,z1},{x0+b,y0,z1-b},{x0+b,y1,z1-b},{x0,y1-b,z1}}, -0.6f, 0, 0.8f, hi);
            quad(new float[][]{{x1-b,y0,z1-b},{x1,y0+b,z1},{x1,y1-b,z1},{x1-b,y1,z1-b}}, 0.6f, 0, 0.8f, col);
            quad(new float[][]{{x0,y0+b,z0},{x0+b,y0,z0+b},{x0+b,y1,z0+b},{x0,y1-b,z0}}, -0.6f, 0, -0.8f, col);
            quad(new float[][]{{x1-b,y0,z0+b},{x1,y0+b,z0},{x1,y1-b,z0},{x1-b,y1,z0+b}}, 0.6f, 0, -0.8f, col);
        }
        // box berpusat cx,cy,cz ukuran sx,sy,sz
        private void box(float cx, float cy, float cz, float sx, float sy, float sz, int col) {
            float x0 = cx - sx / 2, x1 = cx + sx / 2;
            float y0 = cy - sy / 2, y1 = cy + sy / 2;
            float z0 = cz - sz / 2, z1 = cz + sz / 2;
            quad(new float[][]{{x0,y0,z1},{x1,y0,z1},{x1,y1,z1},{x0,y1,z1}}, 0, 0, 1, col);   // panel side
            quad(new float[][]{{x1,y0,z0},{x0,y0,z0},{x0,y1,z0},{x1,y1,z0}}, 0, 0, -1, col);  // belakang
            quad(new float[][]{{x0,y1,z1},{x1,y1,z1},{x1,y1,z0},{x0,y1,z0}}, 0, 1, 0, col);   // atas
            quad(new float[][]{{x0,y0,z0},{x1,y0,z0},{x1,y0,z1},{x0,y0,z1}}, 0, -1, 0, col);  // bawah
            quad(new float[][]{{x0,y0,z0},{x0,y0,z1},{x0,y1,z1},{x0,y1,z0}}, -1, 0, 0, col);  // depan lensa
            quad(new float[][]{{x1,y0,z1},{x1,y0,z0},{x1,y1,z0},{x1,y1,z1}}, 1, 0, 0, col);   // belakang baterai
        }
        private void drawFaces(Canvas c) {
            Collections.sort(faces, (a, b) -> Float.compare(a.depth, b.depth));
            for (Face f : faces) {
                path.reset();
                path.moveTo(f.pts[0][0], f.pts[0][1]);
                for (int i = 1; i < 4; i++) path.lineTo(f.pts[i][0], f.pts[i][1]);
                path.close();
                paint.setStyle(Paint.Style.FILL); paint.setColor(f.color);
                paint.setShader(null);
                c.drawPath(path, paint);
                if (f.stroke) {
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1f);
                    paint.setColor(0x33000000);
                    c.drawPath(path, paint);
                }
            }
            faces.clear(); faceUsed = 0;
        }
        private float animT() {
            if (animKind < 0) return 1f;
            float t = (System.currentTimeMillis() - animStart) / 650f;
            if (t >= 1f) { animKind = -1; return 1f; }
            postInvalidateDelayed(16);
            return 1f - (1f - t) * (1f - t); // ease-out
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = downX = e.getX(); lastY = downY = e.getY();
                    downT = System.currentTimeMillis(); pinchD = 0;
                    velYaw = velPitch = 0; lastMoveT = downT;
                    tYaw = yaw; tPitch = pitch;
                    return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    if (e.getPointerCount() == 2)
                        pinchD = dist(e);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (e.getPointerCount() == 2 && pinchD > 0) {
                        float d = dist(e);
                        tZoom = Math.max(0.65f, Math.min(1.9f, tZoom * d / pinchD));
                        pinchD = d; invalidate();
                    } else if (e.getPointerCount() == 1) {
                        float dx = e.getX() - lastX, dy = e.getY() - lastY;
                        long now = System.currentTimeMillis();
                        float dt = Math.max(8f, now - lastMoveT);
                        // kecepatan untuk inertia, dihaluskan supaya tidak liar
                        velYaw = velYaw * 0.55f + (dx * 0.008f) * (16f / dt) * 0.45f;
                        velPitch = velPitch * 0.55f + (dy * 0.006f) * (16f / dt) * 0.45f;
                        lastMoveT = now;
                        yaw = tYaw = clamp(yaw + dx * 0.008f, -1.65f, 1.65f);
                        pitch = tPitch = clamp(pitch + dy * 0.006f, -0.25f, 1.15f);
                        lastX = e.getX(); lastY = e.getY();
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP: {
                    float moved = Math.abs(e.getX() - downX) + Math.abs(e.getY() - downY);
                    if (moved < dp(14)) { velYaw = velPitch = 0; }
                    else invalidate(); // inertia jalan di onDraw
                    if (moved < dp(14) && System.currentTimeMillis() - downT < 350) {
                        int bestSlot = -1; float bestD = dp(42) * dp(42);
                        for (int i = 0; i < 16; i++) {
                            float dx = e.getX() - slotScr[i][0], dy = e.getY() - slotScr[i][1];
                            float d = dx * dx + dy * dy;
                            if (d < bestD) { bestD = d; bestSlot = i; }
                        }
                        if (bestSlot >= 0) {
                            // sekali ketuk slot langsung daftar opsi part itu;
                            // slot lain saat daftar terbuka mengganti daftar,
                            // tidak ada lock selectedPart.
                            bukaDaftarOpsi(bestSlot);
                            return true;
                        }
                        for (int i = 0; i < 4; i++) {
                            float dx = e.getX() - screwScr[i][0], dy = e.getY() - screwScr[i][1];
                            if (dx * dx + dy * dy < dp(36) * dp(36)) {
                                if (lepas(0) || lepas(1)) { Haptic.error(this); toast("Pasang panel dan mur dulu"); }
                                else if (murKencang < 4) {
                                    murKencang++; Haptic.snap(this); mulaiAnim(1); save(); refresh();
                                    toast("Mur kencang " + murKencang + "/4");
                                } else toast("Semua mur sudah kencang");
                                return true;
                            }
                        }
                    }
                    return true;
                }
            }
            return true;
        }
        private float dist(MotionEvent e) {
            float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1);
            return (float) Math.sqrt(dx * dx + dy * dy);
        }
        private float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

        private int panelColor() {
            if (kz != null && kz.on) return kz.partColor(0);
            int[] pc = {0xFF39FF6A, 0xFFFFB6D2, 0xFF3A3A42, 0xFF17181C, 0xFFDFF2FF,
                0xFFFF4FA3, 0xFF2D9CFF, 0xFF9B5CFF, 0xFFF4F7FA, 0xFFB07A45, 0xFF6B4226,
                0xFFD9E2EC, 0xFFB44AFF, 0xFFBFFFD2};
            return sel[0] < pc.length ? pc[sel[0]] : 0;
        }
        private int murColor(int i) {
            if (kz != null && kz.on) return kz.murColor(i);
            if (sel[1] == 1) return new int[]{0xFF4A7DFF, 0xFFB44AFF, 0xFFFF8A2D, 0xFFFF4FA3}[i];
            int[] mc = {0xFFC0C6CE, 0xFFB44AFF, 0xFFFFB6D2, 0xFFFFC93C, 0xFF2A2B33,
                0xFFD7DEE8, 0xFFE8B4A0, 0xFFB87333, 0xFFC8A13A, 0xFF39FF6A, 0xFFBFFFD2, 0xFFDFF2FF};
            return sel[1] < mc.length ? mc[sel[1]] : 0xFF555555;
        }
        // elips cakram menghadap sumbu X (lensa/mur/dial): lebar mengikuti yaw
        private void discX(Canvas c, float x, float y, float z, float r, int col) {
            float[] p = proj(x, y, z);
            float rw = r * p[3] * (0.30f + 0.70f * Math.abs((float) Math.sin(yaw)));
            float rh = r * p[3];
            paint.setStyle(Paint.Style.FILL); paint.setColor(col); paint.setShader(null);
            c.drawOval(p[0] - rw, p[1] - rh, p[0] + rw, p[1] + rh, paint);
        }
        private void discZ(Canvas c, float x, float y, float z, float r, int col) {
            float[] p = proj(x, y, z);
            float rw = r * p[3] * (0.30f + 0.70f * Math.abs((float) Math.cos(yaw)));
            float rh = r * p[3];
            paint.setStyle(Paint.Style.FILL); paint.setColor(col); paint.setShader(null);
            c.drawOval(p[0] - rw, p[1] - rh, p[0] + rw, p[1] + rh, paint);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), ht = getHeight();
            // transisi sudut preset + inertia seret + zoom halus + LCD flip
            boolean bergerak = false;
            if (Math.abs(velYaw) > 0.0006f || Math.abs(velPitch) > 0.0006f) {
                yaw = clamp(yaw + velYaw, -1.65f, 1.65f);
                pitch = clamp(pitch + velPitch, -0.25f, 1.15f);
                if (yaw <= -1.65f || yaw >= 1.65f) velYaw = 0;
                if (pitch <= -0.25f || pitch >= 1.15f) velPitch = 0;
                velYaw *= 0.92f; velPitch *= 0.92f;
                tYaw = yaw; tPitch = pitch; bergerak = true;
            } else if (Math.abs(tYaw - yaw) > 0.002f || Math.abs(tPitch - pitch) > 0.002f) {
                yaw += (tYaw - yaw) * 0.16f; pitch += (tPitch - pitch) * 0.16f;
                bergerak = true;
            }
            if (Math.abs(tZoom - zoom) > 0.003f) { zoom += (tZoom - zoom) * 0.22f; bergerak = true; }
            float lcdTarget = power ? 1f : 0.25f;
            if (Math.abs(lcdTarget - lcdT) > 0.01f) { lcdT += (lcdTarget - lcdT) * 0.14f; bergerak = true; }
            if (bergerak) postInvalidateDelayed(8); // target 120fps UI
            float t = animT();
            scalePx = Math.min(w, ht) * 0.295f * zoom;
            // varian bodi per jenis kamera terpilih dari daftar
            int mk = MediaKind.of(camPreset);
            String cn = camPreset.name;
            if (camPreset.shape == 9) { modelSX = 0.72f; modelSY = 0.80f; }
            else if (camPreset.shape == 10) { modelSX = 0.50f; modelSY = 1.16f; }
            else if (camPreset.shape == 11) { modelSX = 1.08f; modelSY = 0.72f; }
            else if (camPreset.shape == 12) { modelSX = 0.62f; modelSY = 0.98f; }
            else if (camPreset.shape >= 100) { modelSX = 0.52f; modelSY = 1.18f; }
            else if (cn.contains("BETACAM") || cn.contains("BROADCAST")) { modelSX = 1.18f; modelSY = 0.98f; }
            else if (cn.contains("VHS-C")) { modelSX = 1.0f; modelSY = 1.10f; }
            else if (cn.contains("HI8") || cn.contains("TRV")) { modelSX = 0.90f; modelSY = 0.96f; }
            else if (mk == MediaKind.TAPE) { modelSX = 1.05f; modelSY = 1.0f; }
            else if (mk == MediaKind.FILM) { modelSX = 0.92f; modelSY = 0.92f; }
            else if (mk == MediaKind.INSTANT) { modelSX = 0.84f; modelSY = 1.08f; }
            else if (mk == MediaKind.REEL) { modelSX = 1.0f; modelSY = 1.12f; }
            else if (mk == MediaKind.TUBE) { modelSX = 1.10f; modelSY = 0.82f; }
            else if (mk == MediaKind.CARD || mk == MediaKind.CAMERA) { modelSX = 0.88f; modelSY = 0.98f; }
            else { modelSX = 1f; modelSY = 1f; }
            cxS = w * 0.50f; cyS = ht * 0.52f;

            // meja kayu premium: gradasi + garis papan + vignette
            if (shaderW != w || shaderH != ht) {
                shaderW = w; shaderH = ht;
                mejaShader = new LinearGradient(0, 0, w * 0.35f, ht,
                    new int[]{0xFF5A3E26, MEJA, MEJA2, 0xFF1A120B}, null, Shader.TileMode.CLAMP);
                floorShader = new LinearGradient(0, ht * 0.80f, 0, ht * 0.97f,
                    new int[]{0x33FFB04A, 0x00000000}, null, Shader.TileMode.CLAMP);
            }
            paint.setShader(mejaShader);
            paint.setStyle(Paint.Style.FILL);
            c.drawRoundRect(0, 0, w, ht, dp(24), dp(24), paint);
            paint.setShader(null); paint.setColor(0xFF2A1D12); paint.setStrokeWidth(dp(2));
            for (int i = 1; i < 6; i++) c.drawLine(0, ht * i / 6f, w, ht * i / 6f, paint);
            paint.setColor(0xFFFFB04A); paint.setTextSize(dp(15)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText("MEJA KERJA 3D", dp(16), dp(26), paint);
            paint.setColor(0xFFD8C7AE); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT);
            c.drawText("ketuk slot = daftar opsi · seret putar · cubit zoom", dp(16), dp(46), paint);

            // bayangan meja di bawah kamera
            for (int i = 0; i < 4; i++) {
                paint.setColor(Color.argb(38 - i * 8, 0, 0, 0));
                float ins = i * dp(10);
                c.drawOval(w * 0.12f + ins, ht * 0.74f + ins * 0.4f, w * 0.92f - ins, ht * 0.92f - ins * 0.4f, paint);
            }
            // pantulan lantai halus di bawah bodi
            paint.setShader(floorShader);
            paint.setStyle(Paint.Style.FILL);
            c.drawOval(w * 0.20f, ht * 0.79f, w * 0.84f, ht * 0.96f, paint);
            paint.setShader(null);
            // cahaya panel neon/pastel memantul ke meja (bounce light)
            if (!lepas(0) && power) {
                int pc2 = panelColor();
                paint.setShader(new RadialGradient(w * 0.62f, ht * 0.82f, w * 0.42f,
                    new int[]{Color.argb(70, Color.red(pc2), Color.green(pc2), Color.blue(pc2)), 0x00000000},
                    null, Shader.TileMode.CLAMP));
                paint.setStyle(Paint.Style.FILL);
                c.drawOval(w * 0.22f, ht * 0.66f, w * 1.0f, ht * 0.99f, paint);
                paint.setShader(null);
            }

            float panelOff = (animKind == 0) ? (1f - t) * 0.55f : 0f;      // panel meluncur masuk
            float kasetOff = (animKind == 2) ? (1f - t) * 0.9f : 0f;       // kaset masuk slot
            float battOff  = (animKind == 3) ? (1f - t) * 0.7f : 0f;       // baterai klik
            float kabelT   = (animKind == 5) ? t : 1f;                      // kabel dicolok

            // bayangan kontak rapat di bawah bodi (mengikuti sudut)
            float[] cs1 = proj(-1.55f, -0.66f, 0.45f), cs2 = proj(1.75f, -0.66f, -0.45f);
            paint.setStyle(Paint.Style.FILL); paint.setShader(null);
            for (int i = 0; i < 3; i++) {
                paint.setColor(Color.argb(52 - i * 14, 0, 0, 0));
                float ins = i * dp(9);
                c.drawOval(Math.min(cs1[0], cs2[0]) + ins, ht * 0.755f + ins * 0.35f,
                    Math.max(cs1[0], cs2[0]) - ins, ht * 0.845f - ins * 0.35f, paint);
            }
            // ---- bodi utama bevel bertingkat (matte graphite) ----
            int bodyCol = kz != null && kz.on ? kz.partColor(2) : 0xFF3A3B45;
            bevelBox(0f, 0f, 0f, 2.9f, 1.24f, 1.16f, bodyCol);
            box(0f, -0.50f, 0f, 2.78f, 0.20f, 1.10f, 0xFF26272F);           // alas bawah bertingkat
            box(-0.25f, 0.34f, 0.585f, 1.55f, 0.34f, 0.03f, 0xFF2E2F38);    // strip atas panel
            bevelBox(-1.28f, 0.02f, 0f, 0.42f, 1.05f, 1.02f, 0xFF1E1F26);   // blok lensa depan
            bevelBox(1.18f, 0.30f, 0f, 0.55f, 0.62f, 0.95f, 0xFF34353E);    // bahu belakang atas
            // tekstur matte: titik halus deterministik + alur ventilasi sisi
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 42; i++) {
                float tx = -1.35f + (i * 37 % 100) / 100f * 2.7f;
                float ty = -0.52f + (i * 53 % 100) / 100f * 1.05f;
                float[] tp = proj(tx, ty, 0.595f);
                paint.setColor(i % 2 == 0 ? 0x18FFFFFF : 0x18000000);
                c.drawCircle(tp[0], tp[1], dp(1.4f), paint);
            }
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0xFF1B1C22);
            for (int i = 0; i < 5; i++) {
                float[] va = proj(-1.42f, -0.42f + i * 0.11f, 0.30f);
                float[] vb = proj(-1.42f, -0.42f + i * 0.11f, -0.30f);
                c.drawLine(va[0], va[1], vb[0], vb[1], paint);
            }
            paint.setStyle(Paint.Style.FILL);
            // grip sisi bawah + strap
            if (!lepas(11)) box(0.55f, -0.52f, 0.52f, 1.25f, 0.34f, 0.30f, kz != null && kz.on ? kz.partColor(3) : 0xFF17181D);
            // handle atas: camcorder/cine saja; kamera foto/HP dial + hot shoe
            if (mk == MediaKind.TAPE || mk == MediaKind.REEL) {
                box(-0.85f, 0.78f, 0f, 0.22f, 0.34f, 0.34f, 0xFF23242B);
                box(0.85f, 0.78f, 0f, 0.22f, 0.34f, 0.34f, 0xFF23242B);
                box(0f, 0.98f, 0f, 1.95f, 0.20f, 0.36f, 0xFF2E2F38);
                for (int i = 0; i < 7; i++) // grip handle beralur
                    box(-0.72f + i * 0.24f, 1.09f, 0f, 0.09f, 0.03f, 0.38f, 0xFF17181D);
            } else {
                box(-0.95f, 0.74f, 0f, 0.34f, 0.16f, 0.34f, 0xFFC0C6CE); // dial shutter
                box(0.95f, 0.74f, 0f, 0.34f, 0.16f, 0.34f, 0xFF34353E);  // dial mode
                box(0f, 0.76f, 0f, 0.44f, 0.10f, 0.40f, 0xFFC0C6CE);           // hot shoe
                box(0f, 0.68f, 0f, 0.70f, 0.22f, 0.60f, 0xFF2E2F38);    // pentaprism
            }
            // viewfinder belakang + eyepiece karet (HP/instant tanpa)
            if (camPreset.shape < 100 && mk != MediaKind.INSTANT) {
                box(1.58f, 0.42f, -0.18f, 0.42f, 0.34f, 0.40f, 0xFF1B1C22);
                box(1.86f, 0.42f, -0.18f, 0.18f, 0.44f, 0.52f, 0xFF101114);
                box(1.96f, 0.42f, -0.18f, 0.02f, 0.26f, 0.34f, 0xFF2A6FA8); // kaca eyepiece
            }
            // port samping detail: AV, FireWire/USB-C, mic, headphone + tally LED
            box(1.30f, -0.42f, 0.60f, 0.42f, 0.20f, 0.03f, 0xFF101116);
            discZ(c, 1.18f, -0.42f, 0.63f, 0.045f, 0xFFFFD23C);
            discZ(c, 1.32f, -0.42f, 0.63f, 0.045f, 0xFFC0C6CE);
            discZ(c, 1.45f, -0.42f, 0.63f, 0.045f, 0xFFE8263D);
            discZ(c, -1.30f, 0.52f, 0.55f, 0.05f, power ? 0xFFFF2D2D : 0xFF5A1A1A); // tally
            // baterai belakang
            if (!lepas(3)) {
                float bh3 = sel[3] == 0 ? 0.86f : sel[3] == 1 ? 0.72f : sel[3] == 2 ? 0.56f : 0.64f;
                box(1.68f + battOff, -0.58f + bh3 / 2, 0f, 0.46f, bh3, 0.82f, 0xFF24252C);
                box(1.68f + battOff, -0.58f + bh3 + 0.04f, 0f, 0.40f, 0.08f, 0.70f, 0xFF4A4B55);
                box(1.92f + battOff, -0.58f + bh3 / 2, 0f, 0.03f, bh3 * 0.62f, 0.62f, 0xFFF4F4F4); // label belakang
            }
            // PCB + chip + gear di balik panel
            box(0.62f, 0f, 0.575f, 1.42f, 0.96f, 0.05f, PCB);
            box(0.25f, 0.22f, 0.615f, 0.34f, 0.22f, 0.05f, 0xFF14161A);     // chip utama
            box(1.02f, 0.26f, 0.615f, 0.26f, 0.18f, 0.05f, 0xFF1E2126);
            box(0.30f, -0.28f, 0.615f, 0.20f, 0.14f, 0.05f, 0xFFC8A13A);    // kapasitor emas
            box(1.08f, -0.30f, 0.615f, 0.30f, 0.12f, 0.05f, 0xFF8A8F99);
            box(-0.02f, 0.30f, 0.615f, 0.16f, 0.16f, 0.05f, 0xFFB87333);   // koil tembaga
            box(0.72f, 0.34f, 0.615f, 0.22f, 0.10f, 0.05f, 0xFF22242A);    // RAM
            box(0.05f, -0.34f, 0.615f, 0.34f, 0.07f, 0.04f, 0xFFFF8A2D);   // ribbon cable oranye
            box(1.24f, 0.05f, 0.615f, 0.10f, 0.34f, 0.05f, 0xFFC8A13A);    // konektor emas
            // kaset terlihat di slot (di atas PCB, di bawah panel)
            if (!lepas(2)) {
                box(0.66f, -0.02f, 0.63f + kasetOff, 1.05f, 0.62f, 0.07f, 0xFF191A20);
                box(0.66f, 0.16f, 0.675f + kasetOff, 0.95f, 0.20f, 0.03f, 0xFFF2E7C9); // label kaset
                box(0.66f, 0.245f, 0.69f + kasetOff, 0.95f, 0.05f, 0.03f, sel[2] == 0 ? 0xFF2A6FA8 : sel[2] == 1 ? 0xFFC24A32 : 0xFF7A4A21);
            }
            // slot kaset terbuka bila kaset lepas: rongga gelap + rel
            if (lepas(2)) box(0.66f, -0.02f, 0.60f, 1.10f, 0.66f, 0.04f, 0xFF0B0C0F);
            // panel samping transparan / pastel / smoke / karbon
            if (!lepas(0)) {
                int col = panelColor();
                int alpha = (kz != null && kz.on) ? Color.alpha(col)
                    : sel[0] == 3 || sel[0] >= 9 ? 245 : sel[0] == 2 ? 200 : sel[0] == 1 || sel[0] == 8 ? 215 : sel[0] == 4 ? 80 : 150;
                int pcol = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col));
                box(0.62f, 0f, 0.70f + panelOff, 1.50f, 1.02f, 0.06f, pcol);
            }
            // mic terpasang: bentuk mengikuti jenis varian (semua merek terlihat)
            if (!lepas(7)) {
                String mn = VAR[7][sel[7]];
                if (mn.contains("Lavalier") || mn.contains("Boya")) {
                    box(-0.55f, 1.16f, 0.20f, 0.18f, 0.18f, 0.18f, 0xFF17181D);
                    box(-0.55f, 1.02f, 0.20f, 0.28f, 0.06f, 0.12f, 0xFFC0C6CE);
                    box(-0.40f, 0.92f, 0.24f, 0.05f, 0.28f, 0.05f, 0xFF101116); // kabel lav
                } else if (mn.contains("Wireless") || mn.contains("DJI Mic") || mn.contains("Blink")
                        || mn.contains("Vimo")) {
                    box(-0.85f, 1.22f, 0f, 0.38f, 0.30f, 0.14f, 0xFF17181D);      // RX di shoe
                    box(-0.85f, 1.22f, 0.08f, 0.27f, 0.16f, 0.03f, power ? 0xFF2EE66B : 0xFF232A33);
                    box(-0.35f, 1.20f, 0.22f, 0.24f, 0.24f, 0.12f, 0xFF23242B);   // TX
                } else if (mn.contains("Bawaan")) {
                    discZ(c, -1.28f, 0.52f, 0.60f, 0.055f, 0xFF0B0C0F);
                    discZ(c, -1.12f, 0.52f, 0.60f, 0.055f, 0xFF0B0C0F);
                } else { // shotgun/field/condenser/dynamic/USB: barrel + foam jelas di handle
                    box(-1.05f, 1.04f, 0f, 1.00f, 0.22f, 0.22f, 0xFF1C1D23);
                    box(-1.58f, 1.04f, 0f, 0.26f, 0.30f, 0.30f, 0xFF3A3B44);    // foam
                    box(-0.68f, 0.88f, 0f, 0.16f, 0.22f, 0.16f, 0xFF23242B);    // shock mount
                    box(-0.52f, 1.04f, 0.13f, 0.10f, 0.10f, 0.04f, power ? 0xFF2EE66B : 0xFF8A8F99);
                }
            }
            // lampu LED di shoe atas
            if (sel[10] == 0) {
                box(0.30f, 1.22f, 0f, 0.55f, 0.34f, 0.14f, 0xFF1E1F26);
                box(0.30f, 1.22f, 0.09f, 0.46f, 0.26f, 0.04f, power ? 0xFFFFF3C4 : 0xFFB9C4CC);
            }
            // flash terpasang di shoe belakang: besar, jelas, menyala saat Power
            if (!lepas(12)) {
                box(0.95f, 1.28f, 0f, 0.42f, 0.52f, 0.38f, 0xFF1C1C22);
                box(0.86f, 1.58f, 0f, 0.52f, 0.22f, 0.42f, 0xFF24252C);
                box(0.58f, 1.58f, 0f, 0.05f, 0.16f, 0.34f, power ? 0xFFFFF8D6 : 0xFFFFF3C4);
                box(0.95f, 1.02f, 0.20f, 0.20f, 0.10f, 0.03f, power ? 0xFF2EE66B : 0xFF8A8F99);
            }
            // cage: rangka atas + sisi
            if (sel[11] == 1) {
                box(0f, 0.86f, 0.66f, 2.95f, 0.08f, 0.08f, 0xFF8A8F99);
                box(0f, -0.72f, 0.66f, 2.95f, 0.08f, 0.08f, 0xFF8A8F99);
                box(-1.48f, 0.07f, 0.66f, 0.08f, 1.62f, 0.08f, 0xFF8A8F99);
                box(1.48f, 0.07f, 0.66f, 0.08f, 1.62f, 0.08f, 0xFF8A8F99);
            }
            // aksesoris varian baru tes9 terlihat di model
            if (sel[10] >= 2 && !lepas(10)) { // IR/UV/gel/video/neon di shoe
                int[] lc = {0xFF5A1A1A, 0xFF6B2DFF, 0xFFFF4FA3, 0xFFFFF3C4, 0xFF39FF6A};
                box(0.30f, 1.22f, 0f, 0.55f, 0.34f, 0.14f, 0xFF1E1F26);
                box(0.30f, 1.22f, 0.09f, 0.46f, 0.26f, 0.04f, power ? lc[Math.min(sel[10]-2,4)] : 0xFF3A3B44);
            }
            if (sel[11] >= 2 && !lepas(11)) { // top handle/shoulder/strap/cage kayu
                box(0f, 1.24f, 0f, 1.15f, 0.14f, 0.20f, sel[11] == 5 ? 0xFFB07A45 : 0xFF23242B);
                box(-0.45f, 1.10f, 0f, 0.14f, 0.18f, 0.18f, 0xFF34353E);
                box(0.45f, 1.10f, 0f, 0.14f, 0.18f, 0.18f, 0xFF34353E);
            }
            if (sel[3] == 7) box(1.72f + battOff, -0.10f, 0f, 0.52f, 1.05f, 0.95f, 0xFF17181D); // V-Mount besar
            // ---- geometri khas per keluarga kamera ----
            String fam = keluarga(cn, mk);
            if (fam.equals("BETACAM")) {          // shoulder broadcast lebar + pad bahu
                box(0.95f, -0.72f, 0f, 1.55f, 0.22f, 1.02f, 0xFF17181D);
                box(-1.62f, 0.18f, 0f, 0.30f, 0.72f, 0.78f, 0xFF23242B);   // matte box
                box(1.52f, 0.62f, 0.30f, 0.55f, 0.30f, 0.30f, 0xFF2E2F38); // EVF tabung
                box(0.10f, 0.70f, 0.60f, 1.90f, 0.10f, 0.04f, 0xFFC24A32); // strip merah broadcast
            } else if (fam.equals("VX")) {        // VX/DVX pro: handle XLR + hood lebar
                box(-1.66f, 0.05f, 0f, 0.26f, 0.92f, 0.96f, 0xFF14151B);
                box(-0.55f, 1.14f, 0.28f, 0.62f, 0.16f, 0.20f, 0xFF23242B); // XLR holder
                box(1.30f, -0.18f, 0.60f, 0.30f, 0.44f, 0.04f, 0xFF101116); // panel audio
            } else if (fam.equals("VHSC")) {      // VHS-C chunky + adaptor kaset besar
                box(0.62f, 0.02f, 0.60f, 1.62f, 1.10f, 0.10f, 0xFF2A2B33);
                box(-1.30f, 0.55f, 0f, 0.40f, 0.30f, 0.70f, 0xFF3A3B44);
            } else if (fam.equals("HI8")) {       // Hi8 ramping + LCD besar
                box(-0.10f, 0.62f, 0.60f, 1.70f, 0.08f, 0.04f, 0xFF2A6FA8);
            } else if (fam.equals("SLR")) {       // SLR: grip kanan + prisma + dial bertingkat
                box(1.28f, -0.05f, 0.30f, 0.42f, 1.05f, 0.72f, 0xFF17181D);
                box(-0.95f, 0.86f, 0f, 0.30f, 0.10f, 0.30f, 0xFF8A8F99);
                box(0.95f, 0.86f, 0f, 0.30f, 0.10f, 0.30f, 0xFF34353E);
            } else if (fam.equals("RANGEFINDER")) { // jendela bidik + frameline + tuas film
                box(-0.85f, 0.52f, 0.60f, 0.34f, 0.20f, 0.04f, 0xFF9AD6FF);
                box(-0.30f, 0.52f, 0.60f, 0.22f, 0.20f, 0.04f, 0xFFDFF2FF);
                box(0.55f, 0.52f, 0.60f, 0.30f, 0.20f, 0.04f, 0xFF9AD6FF);
                box(1.30f, 0.78f, 0.20f, 0.55f, 0.08f, 0.16f, 0xFFC0C6CE); // tuas gulung
            } else if (fam.equals("POINTSHOOT")) { // kompak: flash + AF window + lensa geser
                box(-0.75f, 0.48f, 0.60f, 0.52f, 0.22f, 0.04f, 0xFFFFF3C4);
                box(0.05f, 0.48f, 0.60f, 0.28f, 0.18f, 0.04f, 0xFF14151B);
                box(0.85f, 0.48f, 0.60f, 0.20f, 0.18f, 0.04f, 0xFFE8263D);
            } else if (fam.equals("INSTANT")) {   // slot keluar foto + flash + cermin selfie
                box(0f, -0.52f, 0.60f, 1.90f, 0.14f, 0.05f, 0xFF101116);
                box(-0.95f, 0.52f, 0.60f, 0.42f, 0.30f, 0.04f, 0xFFFFF3C4);
                box(0.85f, 0.45f, 0.60f, 0.30f, 0.30f, 0.04f, 0xFFDFF2FF);
            } else if (fam.equals("HP")) {        // HP lawas: layar + keypad + antena
                box(0f, 0.28f, 0.60f, 0.95f, 0.72f, 0.04f, power ? 0xFF9AD6A8 : 0xFF232A33);
                for (int r2 = 0; r2 < 3; r2++) for (int i2 = 0; i2 < 3; i2++)
                    box(-0.32f + i2 * 0.32f, -0.28f - r2 * 0.20f, 0.60f, 0.24f, 0.14f, 0.03f, 0xFF3A3B44);
                box(0.62f, 1.05f, 0f, 0.09f, 0.85f, 0.09f, 0xFF23242B);   // antena
            } else if (fam.equals("CCTV")) {      // box/tube + bracket + ring IR
                box(0.30f, -0.95f, 0f, 0.22f, 0.55f, 0.22f, 0xFF34353E);   // bracket
                box(0.30f, -1.25f, 0f, 0.85f, 0.10f, 0.55f, 0xFF23242B);   // base dinding
                box(-1.55f, 0.42f, 0f, 0.55f, 0.16f, 1.05f, 0xFF2E2F38);   // sunshield
            } else if (fam.equals("CINE")) {      // reel film dua + motor + mag
                box(0.75f, 0.95f, 0f, 0.95f, 0.55f, 0.42f, 0xFF23242B);   // magazine
                box(-0.55f, 0.88f, 0f, 0.70f, 0.40f, 0.36f, 0xFF2E2F38);
            } else if (fam.equals("ACTION")) { // action cam: lensa cembung, layar depan, mount bawah
                box(-1.55f, 0.18f, 0f, 0.55f, 0.82f, 0.82f, 0xFF14151B); // lens housing
                box(0.72f, 0.22f, 0.62f, 0.92f, 0.58f, 0.04f, power ? 0xFF164E63 : 0xFF101820); // layar depan
                box(0f, -0.82f, 0f, 0.72f, 0.22f, 0.42f, 0xFF17191F); // folding fingers/magnetic mount
                box(0f, 0.78f, 0f, 0.48f, 0.14f, 0.42f, 0xFF101116); // shutter atas
                String grip = VAR[11][sel[11]];
                if (grip.contains("Housing") || grip.contains("Waterproof"))
                    box(0f, 0f, 0.78f, 3.05f, 1.42f, 0.05f, 0x5538BDF8); // kaca housing waterproof
                if (grip.contains("Media Mod")) box(0.95f, 0.82f, 0f, 0.85f, 0.28f, 0.55f, 0xFF23242B);
            } else if (fam.equals("GIMBAL")) { // Pocket/Osmo Mobile: kepala gimbal + handle
                box(0f, 0.92f, 0f, 1.05f, 0.62f, 0.72f, cn.contains("MOBILE") ? 0xFF1D4ED8 : 0xFF24272E);
                box(0f, 0.48f, 0f, 0.34f, 0.42f, 0.42f, 0xFF34353E); // motor yaw
                box(0f, -0.18f, 0.62f, 0.72f, 0.92f, 0.04f, power ? 0xFF164E63 : 0xFF101820); // layar handle
                box(0f, -0.92f, 0f, 0.82f, 0.18f, 0.52f, 0xFF17191F);
            } else if (fam.equals("DRONE")) { // Mavic: 4 lengan, motor, propeller, gimbal bawah
                box(-1.25f, 0.42f, 0.42f, 1.15f, 0.16f, 0.20f, 0xFF24272E);
                box(1.25f, 0.42f, 0.42f, 1.15f, 0.16f, 0.20f, 0xFF24272E);
                box(-1.25f, 0.42f, -0.42f, 1.15f, 0.16f, 0.20f, 0xFF24272E);
                box(1.25f, 0.42f, -0.42f, 1.15f, 0.16f, 0.20f, 0xFF24272E);
                box(-1.82f, 0.58f, 0.42f, 0.95f, 0.05f, 0.14f, 0xFF9CA0A8);
                box(1.82f, 0.58f, 0.42f, 0.95f, 0.05f, 0.14f, 0xFF9CA0A8);
                box(-1.82f, 0.58f, -0.42f, 0.95f, 0.05f, 0.14f, 0xFF9CA0A8);
                box(1.82f, 0.58f, -0.42f, 0.95f, 0.05f, 0.14f, 0xFF9CA0A8);
                box(0f, -0.72f, 0f, 0.62f, 0.52f, 0.62f, 0xFF17191F); // gimbal kamera
            } else if (fam.equals("ACTION360")) { // Max 360: lensa depan-belakang
                box(-1.35f, 0.22f, 0f, 0.62f, 0.92f, 0.92f, 0xFF14151B);
                box(1.35f, 0.22f, 0f, 0.62f, 0.92f, 0.92f, 0xFF14151B);
                box(0f, -0.55f, 0.62f, 1.05f, 0.42f, 0.04f, power ? 0xFF0E4D92 : 0xFF101820);
                box(0f, -0.92f, 0f, 0.72f, 0.20f, 0.42f, 0xFF17191F);
            } else if (fam.equals("EKSPERIMEN")) { // modul terbuka: DIP biru + kabel warna
                box(0.62f, 0.30f, 0.66f, 0.85f, 0.22f, 0.05f, 0xFF1D4ED8);
                for (int i2 = 0; i2 < 10; i2++)
                    box(0.28f + i2 * 0.075f, 0.30f, 0.70f, 0.05f, 0.12f, 0.03f, 0xFFF4F4F4);
            }
            String supportName = VAR[13][sel[13]];
            if (supportName.contains("Chesty") || supportName.contains("Chest"))
                box(0f, -1.02f, 0f, 1.85f, 0.16f, 0.72f, 0xFF17191F); // strap dada
            else if (supportName.contains("Helmet"))
                box(0f, -0.98f, 0f, 1.45f, 0.22f, 0.95f, 0xFF34353E); // base helm melengkung
            else if (supportName.contains("Suction"))
                box(0f, -1.00f, 0f, 0.95f, 0.18f, 0.95f, 0xFF101116); // suction cup
            else if (supportName.contains("Magnetic") || supportName.contains("Tripod") || supportName.contains("Shorty"))
                box(0f, -1.00f, 0f, 0.78f, 0.20f, 0.62f, 0xFF23242B); // mount/tripod kecil
            drawFaces(c);

            // ---- detail permukaan sesudah box ----
            // jejak PCB + reel kaset + gear (di bidang panel)
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0xFF5CFF9D);
            float[] t1 = proj(0.05f, -0.38f, 0.61f), t2 = proj(0.45f, 0.05f, 0.61f), t3 = proj(1.20f, -0.38f, 0.61f);
            c.drawLine(t1[0], t1[1], t2[0], t2[1], paint);
            c.drawLine(t2[0], t2[1], t3[0], t3[1], paint);
            if (!lepas(2)) {
                discZ(c, 0.38f, -0.08f, 0.68f + kasetOff, 0.15f, 0xFFF4F4F4);
                discZ(c, 0.94f, -0.08f, 0.68f + kasetOff, 0.15f, 0xFFF4F4F4);
                discZ(c, 0.38f, -0.08f, 0.69f + kasetOff, 0.06f, 0xFF111111);
                discZ(c, 0.94f, -0.08f, 0.69f + kasetOff, 0.06f, 0xFF111111);
            }
            // gear mekanisme berputar saat REC
            float[] gp = proj(1.18f, -0.32f, 0.64f);
            float gr = 0.13f * gp[3];
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(0xFFC8A13A);
            c.drawCircle(gp[0], gp[1], gr, paint);
            float ga = rec ? (System.currentTimeMillis() / 90f) % 6.28f : 0.6f;
            for (int i = 0; i < 6; i++) {
                float a = ga + i * 1.047f;
                c.drawLine(gp[0], gp[1], gp[0] + gr * (float) Math.cos(a), gp[1] + gr * (float) Math.sin(a), paint);
            }
            if (rec) postInvalidateDelayed(90);

            // ---- ekstra khas keluarga sesudah box ----
            if (fam.equals("ACTION") || fam.equals("ACTION360")) {
                discX(c, fam.equals("ACTION360") ? -1.68f : -1.84f, 0.18f, 0f, 0.34f, 0xFF10131C);
                discX(c, fam.equals("ACTION360") ? -1.70f : -1.86f, 0.18f, 0f, 0.20f, 0xFF22344F);
                if (fam.equals("ACTION360")) discX(c, 1.68f, 0.22f, 0f, 0.34f, 0xFF10131C);
            } else if (fam.equals("GIMBAL")) {
                discZ(c, 0f, 0.92f, 0.40f, 0.28f, 0xFF10131C);
                discZ(c, 0f, 0.92f, 0.42f, 0.16f, 0xFF22344F);
            } else if (fam.equals("DRONE")) {
                discZ(c, 0f, -0.72f, 0.34f, 0.24f, 0xFF10131C);
                discZ(c, 0f, -0.72f, 0.36f, 0.13f, 0xFF22344F);
            }
            if (fam.equals("CCTV")) { // ring LED IR mengelilingi lensa
                float[] ic = proj(-1.78f, 0.05f, 0f);
                for (int i = 0; i < 10; i++) {
                    double aa = i * Math.PI / 5;
                    paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                    paint.setColor(power ? 0xFFFFE9A8 : 0xFF5A1A1A);
                    c.drawCircle(ic[0] + 0.62f * ic[3] * 0.55f * (float) Math.cos(aa),
                        ic[1] + 0.62f * ic[3] * (float) Math.sin(aa), dp(3.5f), paint);
                }
            } else if (fam.equals("CINE")) { // dua reel film, berputar saat REC
                float[][] reelC = {{0.75f, 1.05f}, {-0.55f, 0.98f}};
                for (float[] rc2 : reelC) {
                    float[] rp = proj(rc2[0], rc2[1], 0.24f);
                    float rr2 = 0.30f * rp[3];
                    paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0xFF34353E);
                    c.drawCircle(rp[0], rp[1], rr2, paint);
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(0xFFC0C6CE);
                    float ra = rec ? (System.currentTimeMillis() / 70f) % 6.28f : 0.5f;
                    for (int i = 0; i < 5; i++) {
                        double aa = ra + i * 1.257f;
                        c.drawLine(rp[0], rp[1], rp[0] + rr2 * 0.85f * (float) Math.cos(aa),
                            rp[1] + rr2 * 0.85f * (float) Math.sin(aa), paint);
                    }
                    paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFC8A13A);
                    c.drawCircle(rp[0], rp[1], dp(4), paint);
                }
            } else if (fam.equals("INSTANT") && power) { // foto keluar slot bawah
                float[] ip = proj(0f, -0.72f, 0.62f);
                paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0xFFF8F4EC);
                float iw = dp(52), ih = dp(62) * (0.4f + 0.6f * lcdT);
                c.drawRoundRect(ip[0] - iw / 2, ip[1], ip[0] + iw / 2, ip[1] + ih, dp(4), dp(4), paint);
                paint.setColor(0xFFB9D6E8);
                c.drawRect(ip[0] - iw / 2 + dp(6), ip[1] + dp(6), ip[0] + iw / 2 - dp(6), ip[1] + ih - dp(16), paint);
            } else if (fam.equals("VX")) { // ring merah khas lensa pro
                float[] vc = proj(-1.86f, 0.05f, 0f);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(4)); paint.setColor(0xFFE8263D);
                paint.setShader(null);
                c.drawOval(vc[0] - 0.50f * vc[3] * 0.55f, vc[1] - 0.50f * vc[3],
                    vc[0] + 0.50f * vc[3] * 0.55f, vc[1] + 0.50f * vc[3], paint);
                paint.setStyle(Paint.Style.FILL);
            } else if (fam.equals("HP") && power) { // UI layar HP lawas
                float[] hp = proj(0f, 0.28f, 0.63f);
                paint.setColor(0xFF12351F); paint.setTextSize(dp(10)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText(rec ? "● REC" : "KAMERA", hp[0], hp[1], paint);
                paint.setTextSize(dp(8));
                c.drawText("Menu  Pilih", hp[0], hp[1] + dp(22), paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }

            // LCD flip terbuka di sisi panel (HP/film/instant: layar belakang tetap)
            if (camPreset.shape < 100 && mk != MediaKind.FILM && mk != MediaKind.INSTANT) {
            float lo = 0.25f + 0.75f * lcdT; // flip membuka saat Power
            float[][] lcd = {{-0.55f, 0.48f, 0.60f}, {-0.55f - 0.75f * lo, 0.42f, 0.60f + 0.65f * lo},
                             {-0.55f - 0.75f * lo, -0.28f, 0.60f + 0.65f * lo}, {-0.55f, -0.34f, 0.60f}};
            path.reset();
            for (int i = 0; i < 4; i++) {
                float[] p = proj(lcd[i][0], lcd[i][1], lcd[i][2]);
                if (i == 0) path.moveTo(p[0], p[1]); else path.lineTo(p[0], p[1]);
            }
            path.close();
            paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0xFF14151B);
            c.drawPath(path, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0xFF6A6F7A);
            c.drawPath(path, paint);
            float[] lcdC = proj(-0.55f - 0.37f * lo, 0.07f, 0.60f + 0.33f * lo);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(power ? 0xFF0E3A24 : 0xFF232A33);
            float lw = 0.34f * lcdC[3], lh = 0.26f * lcdC[3];
            c.drawRoundRect(lcdC[0] - lw, lcdC[1] - lh, lcdC[0] + lw, lcdC[1] + lh, dp(6), dp(6), paint);
            paint.setColor(power ? GREEN : 0xFF8A97A5); paint.setTextSize(dp(11));
            paint.setTypeface(Typeface.DEFAULT_BOLD); paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(power ? (rec ? "● REC" : "STBY") : "LCD", lcdC[0], lcdC[1] + dp(4), paint);
            paint.setTextAlign(Paint.Align.LEFT);
            // pantulan kaca LCD diagonal
            paint.setColor(0x2EFFFFFF); paint.setStyle(Paint.Style.FILL);
            path.reset();
            path.moveTo(lcdC[0] - lw * 0.7f, lcdC[1] + lh);
            path.lineTo(lcdC[0] - lw * 0.1f, lcdC[1] - lh);
            path.lineTo(lcdC[0] + lw * 0.35f, lcdC[1] - lh);
            path.lineTo(lcdC[0] - lw * 0.25f, lcdC[1] + lh);
            path.close(); c.drawPath(path, paint);
            }

            // lensa: barrel bertingkat + ring fokus bergigi + kaca pantulan
            if (!lepas(6)) {
                float lr = sel[6] == 0 ? 0.56f : sel[6] == 1 ? 0.50f : sel[6] == 2 ? 0.44f : sel[6] == 3 ? 0.52f : 0.46f;
                float lx = sel[6] == 2 ? -1.98f : sel[6] == 4 ? -1.90f : -1.72f;
                discX(c, -1.48f, 0.05f, 0f, lr * 1.04f, 0xFF101116);
                discX(c, lx + 0.16f, 0.05f, 0f, lr, 0xFF23242B);
                // gigi ring fokus
                float[] lc = proj(lx + 0.05f, 0.05f, 0f);
                float rw = lr * lc[3] * (0.30f + 0.70f * Math.abs((float) Math.sin(yaw)));
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(0xFF4A4B55);
                for (int i = 0; i < 18; i++) {
                    double a = i * Math.PI / 9;
                    float ex = lc[0] + rw * (float) Math.cos(a), ey = lc[1] + lr * lc[3] * (float) Math.sin(a);
                    c.drawLine(ex, ey, lc[0] + rw * 0.92f * (float) Math.cos(a),
                        lc[1] + lr * lc[3] * 0.92f * (float) Math.sin(a), paint);
                }
                discX(c, lx, 0.05f, 0f, lr * 0.86f, 0xFF0B0B0D);
                float[] gc = proj(lx - 0.02f, 0.05f, 0f);
                float grw = lr * 0.62f * gc[3] * (0.30f + 0.70f * Math.abs((float) Math.sin(yaw)));
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new RadialGradient(gc[0] - grw * 0.35f, gc[1] - lr * 0.25f * gc[3],
                    Math.max(10f, lr * 0.85f * gc[3]),
                    new int[]{0xFFDFF2FF, 0xFF2A6FA8, 0xFF0A1E33, 0xFF05070C}, null, Shader.TileMode.CLAMP));
                c.drawOval(gc[0] - grw, gc[1] - lr * 0.62f * gc[3], gc[0] + grw, gc[1] + lr * 0.62f * gc[3], paint);
                paint.setShader(null);
                paint.setColor(0xCCFFFFFF);
                c.drawOval(gc[0] - grw * 0.55f, gc[1] - lr * 0.45f * gc[3],
                    gc[0] - grw * 0.05f, gc[1] - lr * 0.12f * gc[3], paint);
                // elemen dalam + aperture blades 7 + coating warna per varian
                int coat = sel[6] == 3 ? 0xFF2A6FA8 : sel[6] == 0 ? 0xFF7A4AFF
                    : sel[6] == 4 ? 0xFF2EE6A8 : 0xFFB44AFF;
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
                paint.setColor(Color.argb(150, Color.red(coat), Color.green(coat), Color.blue(coat)));
                c.drawOval(gc[0] - grw * 0.72f, gc[1] - lr * 0.45f * gc[3],
                    gc[0] + grw * 0.72f, gc[1] + lr * 0.45f * gc[3], paint);
                paint.setColor(0xFF05070C); paint.setStyle(Paint.Style.FILL);
                path.reset();
                for (int k = 0; k < 7; k++) {
                    double aa = k * Math.PI * 2 / 7 + 0.4;
                    float ex = gc[0] + grw * 0.34f * (float) Math.cos(aa);
                    float ey = gc[1] + lr * 0.34f * gc[3] * (float) Math.sin(aa);
                    if (k == 0) path.moveTo(ex, ey); else path.lineTo(ex, ey);
                }
                path.close(); c.drawPath(path, paint);
                paint.setColor(0x99FFFFFF);
                c.drawCircle(gc[0] + grw * 0.30f, gc[1] + lr * 0.28f * gc[3], dp(2.5f), paint);
                // skala fokus/aperture di barrel atas
                paint.setColor(0xFFD8C7AE); paint.setTextSize(dp(8)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                float[] fs = proj(lx + 0.10f, 0.05f + lr + 0.06f, 0f);
                c.drawText("0.3  0.5  1  3  \u221E   F2.8", fs[0], fs[1], paint);
                paint.setTextAlign(Paint.Align.LEFT);
                paint.setColor(Color.WHITE); paint.setTextSize(dp(12)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                float[] lt = proj(-1.75f, -0.78f, 0f);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText("LENSA " + VAR[6][sel[6]].toUpperCase(Locale.US) + " · " + SPEC[6][sel[6]], lt[0], lt[1], paint);
                if (sel[6] == 3) { paint.setColor(0xAA7AC7FF); paint.setStrokeWidth(dp(3)); paint.setStyle(Paint.Style.STROKE); float[] fc = proj(lx, 0.05f, 0f); c.drawLine(fc[0] - dp(70), fc[1], fc[0] + dp(70), fc[1], paint); paint.setStyle(Paint.Style.FILL); }
                paint.setTextAlign(Paint.Align.LEFT);
            } else {
                discX(c, -1.50f, 0.05f, 0f, 0.42f, 0xFF33343C);
                discX(c, -1.52f, 0.05f, 0f, 0.30f, 0xFF101116);
            }

            // label kaset + baterai teks detail
            if (!lepas(2)) {
                float[] kt = proj(0.66f, 0.16f, 0.71f + kasetOff);
                paint.setColor(0xFF22242A); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText("MORA " + VAR[2][sel[2]], kt[0], kt[1] + dp(4), paint);
                paint.setTextAlign(Paint.Align.LEFT);
                // sekrup kaset sudut
                float[] ks1 = proj(0.20f, -0.26f, 0.69f + kasetOff), ks2 = proj(1.12f, -0.26f, 0.69f + kasetOff);
                discZ(c, 0.20f, -0.26f, 0.69f + kasetOff, 0.035f, 0xFFC0C6CE);
                discZ(c, 1.12f, -0.26f, 0.69f + kasetOff, 0.035f, 0xFFC0C6CE);
            }
            if (!lepas(3)) {
                float[] bt = proj(1.95f + battOff, -0.18f, 0f);
                paint.setColor(0xFF111111); paint.setTextSize(dp(11)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText(VAR[3][sel[3]], bt[0], bt[1], paint);
                paint.setTextSize(dp(9)); paint.setColor(0xFF555555);
                c.drawText(SPEC[3][sel[3]], bt[0], bt[1] + dp(13), paint);
                paint.setTextAlign(Paint.Align.LEFT);
                for (int i = 0; i < 3; i++) // kontak emas atas baterai
                    discZ(c, 1.68f + battOff, 0.34f, -0.22f + i * 0.22f, 0.035f, 0xFFFFC93C);
            }
            // diode LED panel / ring light
            if (sel[10] == 0) {
                for (int r2 = 0; r2 < 3; r2++) for (int i = 0; i < 5; i++)
                    discZ(c, 0.13f + i * 0.085f, 1.32f - r2 * 0.10f, 0.12f, 0.022f,
                        power ? 0xFFFFFFFF : 0xFF8A97A5);
            } else if (sel[10] == 1) {
                float[] rc = proj(-1.95f, 0.05f, 0f);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(9));
                paint.setColor(power ? 0xFFFFF3C4 : 0xFFB9C4CC); paint.setShader(null);
                c.drawCircle(rc[0], rc[1], 0.52f * rc[3], paint);
                paint.setStyle(Paint.Style.FILL);
            }
            // jahitan grip
            if (sel[11] == 0) {
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2f); paint.setColor(0xFFFFE9A8);
                paint.setPathEffect(new DashPathEffect(new float[]{6f, 5f}, 0f));
                float[][] gc = {{-0.02f, -0.38f}, {1.12f, -0.38f}, {1.12f, -0.68f}, {-0.02f, -0.68f}};
                path.reset();
                for (int i = 0; i < 4; i++) {
                    float[] pp = proj(gc[i][0], gc[i][1], 0.68f);
                    if (i == 0) path.moveTo(pp[0], pp[1]); else path.lineTo(pp[0], pp[1]);
                }
                path.close(); c.drawPath(path, paint);
                paint.setPathEffect(null); paint.setStyle(Paint.Style.FILL);
            }
            // tombol REC merah + dial mode di atas belakang
            discZ(c, 1.05f, 0.68f, 0.30f, 0.11f, kz != null && kz.on ? kz.partColor(5) : RED);
            discZ(c, 1.05f, 0.68f, 0.32f, 0.06f, 0xFFFF8A8A);
            discZ(c, 0.55f, 0.66f, 0.42f, 0.14f, kz != null && kz.on ? kz.partColor(6) : 0xFF3A3B44);
            discZ(c, 0.55f, 0.66f, 0.44f, 0.05f, 0xFFC0C6CE);
            if (kz != null && kz.on) discZ(c, 1.28f, 0.68f, 0.30f, 0.045f, kz.ledCol); // LED custom
            // label Mora di bodi + tulisan panel
            float[] lb = proj(-0.30f, 0.50f, 0.60f);
            paint.setColor(0xFFF4EFFF); paint.setTextSize(dp(15)); paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setColor(kz != null && kz.on ? kz.partColor(10) : 0xFFF4EFFF);
            c.drawText(kz != null && kz.on ? kz.label : "MORA", lb[0], lb[1], paint);
            paint.setTextSize(dp(10)); paint.setColor(0xFFD8C7AE);
            c.drawText(camPreset.name + " · " + MediaKind.format(camPreset), lb[0], lb[1] + dp(15), paint);
            float[] pt = proj(0.62f, -0.44f, 0.75f + panelOff);
            paint.setTextSize(dp(11)); paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(lepas(0) ? 0xFFFF8A8A : Color.WHITE);
            c.drawText(lepas(0) ? "PANEL LEPAS · PCB TERBUKA"
                : "PANEL " + VAR[0][sel[0]].toUpperCase(Locale.US)
                    + (lepas(2) ? " · TANPA KASET" : " · " + VAR[2][sel[2]].toUpperCase(Locale.US)), pt[0], pt[1], paint);
            paint.setTextAlign(Paint.Align.LEFT);
            // outline panel menyala mengikuti bidang panel
            if (!lepas(0)) {
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(panelColor());
                float[][] pc = {{-0.13f, 0.51f}, {1.37f, 0.51f}, {1.37f, -0.51f}, {-0.13f, -0.51f}};
                path.reset();
                for (int i = 0; i < 4; i++) {
                    float[] pp = proj(pc[i][0], pc[i][1], 0.74f + panelOff);
                    if (i == 0) path.moveTo(pp[0], pp[1]); else path.lineTo(pp[0], pp[1]);
                }
                path.close(); c.drawPath(path, paint);
            }
            // karbon: anyaman 2x2 checker mengikuti bidang panel
            if (sel[0] == 3) {
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                for (int r2 = 0; r2 < 8; r2++) for (int i = 0; i < 12; i++) {
                    if ((r2 + i) % 2 != 0) continue;
                    float fx = -0.08f + i * 0.125f, fy = -0.48f + r2 * 0.125f;
                    path.reset();
                    float[][] cell = {{fx, fy}, {fx + 0.125f, fy}, {fx + 0.125f, fy + 0.125f}, {fx, fy + 0.125f}};
                    for (int k = 0; k < 4; k++) {
                        float[] pp = proj(cell[k][0], cell[k][1], 0.74f + panelOff);
                        if (k == 0) path.moveTo(pp[0], pp[1]); else path.lineTo(pp[0], pp[1]);
                    }
                    path.close();
                    paint.setColor(0xFF34363F);
                    c.drawPath(path, paint);
                }
            }
            // pantulan diagonal panel transparan/chrome/hologram
            if (!lepas(0) && sel[0] != 3) {
                paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0x26FFFFFF);
                path.reset();
                float[][] shine = {{0.05f, -0.50f}, {0.45f, 0.50f}, {0.75f, 0.50f}, {0.35f, -0.50f}};
                for (int k = 0; k < 4; k++) {
                    float[] pp = proj(shine[k][0], shine[k][1], 0.75f + panelOff);
                    if (k == 0) path.moveTo(pp[0], pp[1]); else path.lineTo(pp[0], pp[1]);
                }
                path.close(); c.drawPath(path, paint);
            }
            // stiker die-cut realistis mengikuti bidang panel/bodi (perspektif bidang)
            if (!lepas(8)) {
                Random r = new Random(9);
                int finish = sel[8] == 4 || sel[8] == 6 ? 2 : sel[8] == 7 ? 4
                    : sel[8] == 8 ? 5 : sel[8] == 9 ? 6 : sel[8] == 10 ? 8 : 1;
                int nSt = kz != null && kz.on ? kz.stickerN : 9;
                for (int i = 0; i < nSt; i++) {
                    float sx = -1.05f + r.nextFloat() * 2.15f, sy = -0.38f + r.nextFloat() * 0.76f;
                    float[] sp = proj(sx, sy, 0.76f + panelOff);
                    float[] sp2 = proj(sx + 0.42f, sy, 0.76f + panelOff);
                    float sw = Math.max(dp(26), Math.abs(sp2[0] - sp[0]));
                    StickerArt.draw(c, sp[0] + sw / 2, sp[1], sw,
                        r.nextInt(12), r.nextInt(30), finish, r.nextInt(41) - 20);
                }
            }
            // strap grip melengkung
            if (!lepas(11)) {
                float[] s1 = proj(1.15f, 0.30f, 0.62f), s2 = proj(1.30f, -0.55f, 0.62f);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(7)); paint.setColor(kz != null && kz.on ? kz.strapCol : 0xFF14151B);
                path.reset(); path.moveTo(s1[0], s1[1]);
                path.quadTo(Math.max(s1[0], s2[0]) + dp(38), (s1[1] + s2[1]) / 2, s2[0], s2[1]);
                c.drawPath(path, paint);
            }

            // capture device 3D-ish di meja + kabel ke kamera dan HP
            if (!lepas(4)) {
                float dx = w * 0.60f, dy = ht * 0.865f, dw = w * 0.26f, dh = dp(40);
                // kabel kamera -> capture (animasi colok)
                if (!lepas(5)) {
                    float[] port = proj(1.45f, -0.35f, 0.35f);
                    float ex = port[0] + (dx + dw * 0.5f - port[0]) * kabelT;
                    float ey = port[1] + (dy - port[1]) * kabelT;
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(5));
                    paint.setColor(0x55000000);
                    path.reset(); path.moveTo(port[0], port[1] + dp(10));
                    path.cubicTo(port[0] + dp(30), port[1] + dp(56), ex - dp(40), ey - dp(20), ex, ey + dp(10));
                    c.drawPath(path, paint);
                    if (sel[5] == 2) { // RCA tiga kabel kuning/putih/merah
                        int[] rc = {0xFFFFD23C, 0xFFFFFFFF, 0xFFE8263D};
                        for (int i = 0; i < 3; i++) {
                            paint.setColor(rc[i]);
                            path.reset(); path.moveTo(port[0], port[1] + (i - 1) * dp(7));
                            path.cubicTo(port[0] + dp(30), port[1] + dp(46) + (i - 1) * dp(7),
                                ex - dp(40), ey - dp(30) + (i - 1) * dp(7), ex, ey + (i - 1) * dp(7));
                            c.drawPath(path, paint);
                            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF22242A);
                            c.drawCircle(ex, ey + (i - 1) * dp(7), dp(6), paint);
                            paint.setStyle(Paint.Style.STROKE);
                        }
                    } else {
                        paint.setColor(sel[5] == 0 ? 0xFF2A6FA8 : sel[5] == 1 ? 0xFFC24A32 : 0xFF22242A);
                        if (!masalah().isEmpty()) paint.setColor(0xFFFF8A2D);
                        path.reset(); path.moveTo(port[0], port[1]);
                        path.cubicTo(port[0] + dp(30), port[1] + dp(46), ex - dp(40), ey - dp(30), ex, ey);
                        c.drawPath(path, paint);
                        // konektor di ujung: FireWire kotak, TRRS jack ruas, S-Video bulat 4pin
                        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFC0C6CE);
                        if (sel[5] == 3) {
                            c.drawCircle(ex, ey, dp(9), paint);
                            paint.setColor(0xFFFFC93C);
                            for (int i = 0; i < 4; i++)
                                c.drawCircle(ex + (i % 2 == 0 ? -dp(3) : dp(3)), ey + (i < 2 ? -dp(3) : dp(3)), dp(1.6f), paint);
                        } else if (sel[5] == 1) {
                            for (int i = 0; i < 4; i++) {
                                paint.setColor(i % 2 == 0 ? 0xFFC0C6CE : 0xFF111111);
                                c.drawRect(ex + i * dp(5), ey - dp(3), ex + i * dp(5) + dp(4), ey + dp(3), paint);
                            }
                        } else {
                            c.drawRoundRect(ex - dp(4), ey - dp(6), ex + dp(12), ey + dp(6), dp(3), dp(3), paint);
                        }
                        paint.setStyle(Paint.Style.STROKE);
                    }
                    // kabel capture -> HP
                    paint.setColor(0xFF8A8F99);
                    path.reset(); path.moveTo(dx + dw, dy + dh / 2);
                    path.cubicTo(dx + dw + dp(26), dy + dh / 2, w * 0.90f, ht * 0.84f, w * 0.925f, ht * 0.88f);
                    c.drawPath(path, paint);
                }
                // bodi capture berlapis (atas terang, depan gelap) + layar PowerPlay
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                paint.setColor(0xFF34353E);
                c.drawRoundRect(dx + dp(8), dy - dp(12), dx + dw + dp(8), dy + dh - dp(12), dp(10), dp(10), paint);
                paint.setColor(sel[4] == 2 ? 0xFFF2C41C : 0xFF1C1C22);
                c.drawRoundRect(dx, dy, dx + dw, dy + dh, dp(10), dp(10), paint);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0xFF6A6F7A);
                c.drawRoundRect(dx, dy, dx + dw, dy + dh, dp(10), dp(10), paint);
                if (sel[4] == 1) { // PowerPlay LCD 2,4"
                    paint.setStyle(Paint.Style.FILL); paint.setColor(power ? 0xFF0E3A24 : 0xFF232A33);
                    c.drawRoundRect(dx + dp(8), dy + dp(7), dx + dw * 0.58f, dy + dh - dp(7), dp(5), dp(5), paint);
                    paint.setColor(power ? GREEN : 0xFF8A97A5); paint.setTextSize(dp(10));
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    c.drawText(power ? "REC 720p" : "PowerPlay", dx + dp(12), dy + dh / 2 + dp(4), paint);
                }
                if (sel[4] == 2) { // port RCA EasyCAP
                    int[] rc = {0xFFFFD23C, 0xFFFFFFFF, 0xFFE8263D};
                    for (int i = 0; i < 3; i++) {
                        paint.setStyle(Paint.Style.FILL); paint.setColor(rc[i]);
                        c.drawCircle(dx + dw * (0.68f + i * 0.11f), dy + dh * 0.5f, dp(7), paint);
                        paint.setColor(0xFF111111);
                        c.drawCircle(dx + dw * (0.68f + i * 0.11f), dy + dh * 0.5f, dp(2.5f), paint);
                    }
                }
                if (sel[4] == 0) { // port FireWire 4pin/6pin
                    paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF000000);
                    c.drawRoundRect(dx + dw * 0.60f, dy + dh * 0.34f, dx + dw * 0.76f, dy + dh * 0.66f, dp(3), dp(3), paint);
                    c.drawRoundRect(dx + dw * 0.80f, dy + dh * 0.34f, dx + dw * 0.95f, dy + dh * 0.66f, dp(3), dp(3), paint);
                }
                if (sel[4] == 1 || sel[4] == 3) { // slot microSD + kartu bila terpasang
                    paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF000000);
                    c.drawRoundRect(dx + dw * 0.62f, dy + dh * 0.72f, dx + dw * 0.92f, dy + dh * 0.84f, dp(2), dp(2), paint);
                    if (!lepas(9)) PartArt.draw(c, 9, sel[9], dx + dw * 0.66f, dy - dp(34), dp(30), dp(40));
                }
                // LED capture menyala hijau saat kabel cocok, merah saat salah
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(kabelCocok() ? GREEN : RED);
                c.drawCircle(dx + dw - dp(14), dy + dp(13), dp(6), paint);
                paint.setColor(sel[4] == 2 ? 0xFF222222 : Color.WHITE); paint.setTextSize(dp(11));
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                c.drawText(VAR[4][sel[4]] + (lepas(5) ? "" : " · " + VAR[5][sel[5]]),
                    dx + dp(8), dy + dh + dp(16), paint);
                // HP di kanan meja
                paint.setColor(0xFF101116);
                c.drawRoundRect(w * 0.905f, ht * 0.80f, w * 0.975f, ht * 0.96f, dp(8), dp(8), paint);
                paint.setColor(power ? 0xFF1E4A30 : 0xFF232A33);
                c.drawRoundRect(w * 0.915f, ht * 0.815f, w * 0.965f, ht * 0.945f, dp(5), dp(5), paint);
            }

            // aksesori meja detail: support, monitor, field recorder
            float ax = dp(10), ay = ht - dp(86);
            if (!lepas(13)) { PartArt.draw(c, 13, sel[13], ax, ay, dp(74), dp(74)); ax += dp(80); }
            if (!lepas(14)) { PartArt.draw(c, 14, sel[14], ax, ay, dp(92), dp(74)); ax += dp(98); }
            if (!lepas(15)) { PartArt.draw(c, 15, sel[15], ax, ay, dp(66), dp(74)); ax += dp(72); }
            if (!lepas(12)) { PartArt.draw(c, 12, sel[12], ax, ay, dp(62), dp(74)); }

            // mur 4 titik di panel: kepala sesuai varian, berputar saat dikencangkan
            float[][] screw3 = {{-0.02f, 0.40f}, {1.26f, 0.40f}, {-0.02f, -0.40f}, {1.26f, -0.40f}};
            float spin = (animKind == 1) ? (1f - t) * 6.28f : 0f;
            for (int i = 0; i < 4; i++) {
                float[] p = proj(screw3[i][0], screw3[i][1], 0.75f + panelOff);
                screwScr[i][0] = p[0]; screwScr[i][1] = p[1];
                float r = dp(11) + (kz != null && kz.on ? kz.murSize * dp(4) : dp(2));
                // bayangan + badan mur gradasi logam
                paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0x55000000);
                c.drawCircle(p[0] + dp(2), p[1] + dp(3), r, paint);
                int mc = murColor(i);
                paint.setShader(new RadialGradient(p[0] - r * 0.4f, p[1] - r * 0.4f, r * 1.6f,
                    new int[]{0xFFFFFFFF, mc, 0xFF2A2B33}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(p[0], p[1], r, paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.5f); paint.setColor(0x44000000);
                c.drawCircle(p[0], p[1], r * 0.82f, paint);
                if (i < murKencang) {
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(GREEN);
                    c.drawCircle(p[0], p[1], r + dp(3.5f), paint);
                }
                // kepala: titanium Phillips, burnt Torx, pastel hex, emas flat
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(0xFF16161A);
                float a = (i < murKencang ? 0f : 0.7f) + spin;
                int head = (kz != null && kz.on) ? kz.murHead : sel[1];
                if (head == 1 || head == 3 && (kz == null || !kz.on)) { // flat
                    c.drawLine(p[0] - r * 0.62f * (float) Math.cos(a), p[1] - r * 0.62f * (float) Math.sin(a),
                        p[0] + r * 0.62f * (float) Math.cos(a), p[1] + r * 0.62f * (float) Math.sin(a), paint);
                } else if (head == 3 && kz != null && kz.on || head == 2 && (kz == null || !kz.on)) { // hex
                    path.reset();
                    for (int k = 0; k < 6; k++) {
                        double aa = a + k * Math.PI / 3;
                        float ex = p[0] + r * 0.55f * (float) Math.cos(aa);
                        float ey = p[1] + r * 0.55f * (float) Math.sin(aa);
                        if (k == 0) path.moveTo(ex, ey); else path.lineTo(ex, ey);
                    }
                    path.close(); c.drawPath(path, paint);
                } else { // Phillips / Torx bintang
                    int arms = head == 2 && kz != null && kz.on ? 3 : head == 1 && (kz == null || !kz.on) ? 3 : head == 4 ? 3 : 2;
                    for (int k = 0; k < arms; k++) {
                        double aa = a + k * Math.PI / arms;
                        c.drawLine(p[0] - r * 0.62f * (float) Math.cos(aa), p[1] - r * 0.62f * (float) Math.sin(aa),
                            p[0] + r * 0.62f * (float) Math.cos(aa), p[1] + r * 0.62f * (float) Math.sin(aa), paint);
                    }
                }
            }


            // ---- slot pasang menyala + garis panduan + ghost snap ----
            for (int i = 0; i < 16; i++) {
                if (i == 4) { slotScr[i][0] = w * 0.73f; slotScr[i][1] = ht * 0.865f; }
                else if (i == 9) { slotScr[i][0] = w * 0.80f; slotScr[i][1] = ht * 0.79f; }
                else {
                    float[] sp = proj(SLOT3[i][0], SLOT3[i][1], SLOT3[i][2]);
                    slotScr[i][0] = sp[0]; slotScr[i][1] = sp[1];
                }
            }
            if (tabAktif == 0 || dragPart >= 0 || selectedPart >= 0) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 260.0);
                // label hanya slot target terpilih dan slot kosong penting
                // (kaset/baterai/kabel); slot lain titik kecil tanpa label
                // supaya kamera 3D terlihat jelas dan label tidak bertumpuk.
                float[][] labelRect = new float[16][4];
                int labelN = 0;
                for (int i = 0; i < 16; i++) {
                    boolean target = i == selectedPart || i == dragPart;
                    boolean kosongPenting = selectedPart < 0 && dragPart < 0
                        && lepas(i) && (i == 2 || i == 3 || i == 5);
                    boolean showLabel = target || kosongPenting;
                    int col = target ? ORANGE : lepas(i) ? 0xFFFFC93C
                        : partCocok(i) ? GREEN : RED;
                    float r = target ? dp(15 + pulse * 4) : showLabel ? dp(10) : dp(5.5f);
                    float sx = slotScr[i][0], sy = slotScr[i][1];
                    if (showLabel) {
                        // garis panduan putus-putus ke label
                        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
                        paint.setColor(Color.argb(170, Color.red(col), Color.green(col), Color.blue(col)));
                        paint.setPathEffect(new DashPathEffect(new float[]{7f, 6f}, 0f));
                        c.drawLine(sx, sy - r, sx, sy - r - dp(12), paint);
                        paint.setPathEffect(null);
                    }
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(target ? 2.5f : 1.5f));
                    paint.setColor(Color.argb(target || showLabel ? 255 : 150,
                        Color.red(col), Color.green(col), Color.blue(col)));
                    c.drawCircle(sx, sy, r, paint);
                    paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                    paint.setColor(Color.argb(target ? 90 : showLabel ? 45 : 28,
                        Color.red(col), Color.green(col), Color.blue(col)));
                    c.drawCircle(sx, sy, r, paint);
                    paint.setColor(Color.WHITE);
                    c.drawCircle(sx, sy, dp(target ? 3 : 2), paint);
                    if (!showLabel) continue;
                    // label slot, digeser naik bila menabrak label lain
                    String lab = PART[i].toUpperCase(Locale.US);
                    paint.setTextSize(dp(9)); paint.setTypeface(Typeface.DEFAULT_BOLD);
                    float tw = paint.measureText(lab) + dp(10);
                    float lx = Math.max(dp(2), Math.min(w - tw - dp(2), sx - tw / 2));
                    float ly = Math.max(dp(34), sy - r - dp(28));
                    for (int guard = 0; guard < 6; guard++) {
                        boolean tabrak = false;
                        for (int k = 0; k < labelN; k++) {
                            if (lx < labelRect[k][2] && lx + tw > labelRect[k][0]
                                    && ly < labelRect[k][3] && ly + dp(16) > labelRect[k][1]) {
                                tabrak = true; break;
                            }
                        }
                        if (!tabrak || ly <= dp(36)) break;
                        ly -= dp(18);
                    }
                    labelRect[labelN][0] = lx; labelRect[labelN][1] = ly;
                    labelRect[labelN][2] = lx + tw; labelRect[labelN][3] = ly + dp(16);
                    labelN++;
                    paint.setColor(0xD914101F);
                    c.drawRoundRect(lx, ly, lx + tw, ly + dp(16), dp(8), dp(8), paint);
                    paint.setColor(col); paint.setTextAlign(Paint.Align.CENTER);
                    c.drawText(lab, lx + tw / 2, ly + dp(12), paint);
                    paint.setTextAlign(Paint.Align.LEFT);
                }
                // garis seret dari slot tujuan ke jari + bayangan part melayang
                if (dragPart >= 0) {
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3));
                    paint.setColor(ORANGE);
                    paint.setPathEffect(new DashPathEffect(new float[]{10f, 7f}, 0f));
                    c.drawLine(slotScr[dragPart][0], slotScr[dragPart][1], dragX, dragY, paint);
                    paint.setPathEffect(null);
                    paint.setStyle(Paint.Style.FILL); paint.setColor(0x66000000);
                    c.drawOval(dragX - dp(34), dragY + dp(30), dragX + dp(34), dragY + dp(46), paint);
                }
                // pulse hanya saat ada target/seret: tanpa itu meja diam, hemat baterai
                if (selectedPart >= 0 || dragPart >= 0) postInvalidateDelayed(120);
            }
            // ghost part meluncur snap ke slot saat animasi pasang
            if (animKind >= 0 && animKind < 16 && t < 1f) {
                float gx = slotScr[animKind][0], gy = slotScr[animKind][1];
                float off = (1f - t) * dp(74);
                paint.setStyle(Paint.Style.FILL); paint.setShader(null); paint.setColor(0x66000000);
                c.drawOval(gx - dp(36), gy + dp(24), gx + dp(36), gy + dp(40), paint);
                int gv = Math.min(sel[animKind], VAR[animKind].length - 2);
                c.save();
                c.translate(0, -off);
                PartArt.draw(c, animKind, gv, gx - dp(38), gy - dp(38), dp(76), dp(76));
                c.restore();
            }

            // glitch saat REC
            if (rec) {
                Random r = new Random(System.currentTimeMillis() / 120);
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                for (int i = 0; i < 6; i++) {
                    paint.setColor(Color.argb(90, r.nextInt(255), 255, r.nextInt(255)));
                    c.drawRect(0, r.nextFloat() * ht, w, r.nextFloat() * ht + dp(4), paint);
                }
                postInvalidateDelayed(140);
            }
        }
    }
}
