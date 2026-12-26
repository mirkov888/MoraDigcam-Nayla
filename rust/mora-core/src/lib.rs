//! Inti Rust Mora Digcam Nayla, migrasi bertahap dari Java.
//! Tahap 1: logika murni resep, diagnosis rig, LUT .cube, blend Intensity.
//! Kamera, GPU shader, encoder, dan UI tetap Java/Android.
//! JNI bridge di bawah memakai tipe mentah supaya tanpa dependency eksternal;
//! sisi Java (RustCore.java) selalu punya fallback Java bila .so tidak ada.

pub mod lut;
pub mod recipe;
pub mod rig;

/// Blend satu kanal warna: hasil = master + (efek - master) * intensity.
/// Intensity dijepit 0..=1. Master bersih tidak pernah diubah di tempat.
pub fn blend_channel(master: u8, effect: u8, intensity: f32) -> u8 {
    let t = intensity.clamp(0.0, 1.0);
    let v = master as f32 + (effect as f32 - master as f32) * t;
    v.round().clamp(0.0, 255.0) as u8
}

/// Blend pixel RGBA packed 0xAARRGGBB, alpha dari master dipertahankan.
pub fn blend_pixel(master: u32, effect: u32, intensity: f32) -> u32 {
    let a = master & 0xFF00_0000;
    let r = blend_channel((master >> 16) as u8, (effect >> 16) as u8, intensity) as u32;
    let g = blend_channel((master >> 8) as u8, (effect >> 8) as u8, intensity) as u32;
    let b = blend_channel(master as u8, effect as u8, intensity) as u32;
    a | (r << 16) | (g << 8) | b
}

// ---------------------------------------------------------------- JNI bridge
// Nama fungsi mengikuti konvensi JNI: Java_<package>_<class>_<method>.
// Tipe JNIEnv/jobject/jint/jfloat disederhanakan ke pointer/i32/f32 karena
// fungsi-fungsi ini tidak menyentuh objek Java sama sekali.

#[no_mangle]
pub extern "C" fn Java_com_mora_digcam_RustCore_nativeVersion(
    _env: *mut core::ffi::c_void,
    _cls: *mut core::ffi::c_void,
) -> i32 {
    1
}

#[no_mangle]
pub extern "C" fn Java_com_mora_digcam_RustCore_nativeBlendPixel(
    _env: *mut core::ffi::c_void,
    _cls: *mut core::ffi::c_void,
    master: i32,
    effect: i32,
    intensity: f32,
) -> i32 {
    blend_pixel(master as u32, effect as u32, intensity) as i32
}

#[no_mangle]
pub extern "C" fn Java_com_mora_digcam_RustCore_nativeRigScore(
    _env: *mut core::ffi::c_void,
    _cls: *mut core::ffi::c_void,
    signal_ok: i32,
    battery_pct: i32,
    media_left_pct: i32,
    parts_installed: i32,
    parts_total: i32,
) -> i32 {
    rig::score(
        signal_ok != 0,
        battery_pct,
        media_left_pct,
        parts_installed,
        parts_total,
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn blend_intensity_nol_adalah_master() {
        assert_eq!(blend_pixel(0xFF10_2030, 0xFFAA_BBCC, 0.0), 0xFF10_2030);
    }

    #[test]
    fn blend_intensity_satu_adalah_efek_alpha_master() {
        assert_eq!(blend_pixel(0x8010_2030, 0xFFAA_BBCC, 1.0), 0x80AA_BBCC);
    }

    #[test]
    fn blend_setengah_di_tengah() {
        assert_eq!(blend_channel(0, 100, 0.5), 50);
        assert_eq!(blend_channel(200, 100, 2.0), 100); // dijepit
    }
}
