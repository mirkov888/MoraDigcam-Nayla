//! Diagnosis rig Simulasi Rakit: skor 0..=1000 dari sinyal, baterai,
//! sisa media, dan kelengkapan part. Cermin logika Java, dites di Rust.

pub fn score(
    signal_ok: bool,
    battery_pct: i32,
    media_left_pct: i32,
    parts_installed: i32,
    parts_total: i32,
) -> i32 {
    if !signal_ok {
        return 0; // NO SIGNAL: rig belum bisa rekam, skor nol jujur
    }
    let bat = battery_pct.clamp(0, 100) as f32 / 100.0;
    let media = media_left_pct.clamp(0, 100) as f32 / 100.0;
    let parts = if parts_total > 0 {
        (parts_installed.clamp(0, parts_total) as f32) / parts_total as f32
    } else {
        1.0
    };
    ((bat * 0.3 + media * 0.3 + parts * 0.4) * 1000.0).round() as i32
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn no_signal_skor_nol() {
        assert_eq!(score(false, 100, 100, 8, 8), 0);
    }

    #[test]
    fn lengkap_penuh_seribu() {
        assert_eq!(score(true, 100, 100, 8, 8), 1000);
    }

    #[test]
    fn setengah_masuk_akal() {
        let s = score(true, 50, 50, 4, 8);
        assert!((450..=550).contains(&s));
    }
}
