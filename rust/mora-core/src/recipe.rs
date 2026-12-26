//! Kode resep preset: encode/decode + checksum, format teks pendek untuk QR.
//! Format: MORA1-<preset>-<intensity>-<seed>-<checksum hex 4>

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Recipe {
    pub preset: String,
    pub intensity: u8, // 0..=100
    pub seed: u32,
}

fn checksum(s: &str) -> u16 {
    // FNV-1a 16 bit, cukup untuk deteksi salah ketik kode resep.
    let mut h: u16 = 0x811c;
    for b in s.bytes() {
        h ^= b as u16;
        h = h.wrapping_mul(0x0193);
    }
    h
}

pub fn encode(r: &Recipe) -> String {
    let body = format!(
        "MORA1-{}-{}-{}",
        r.preset.replace('-', "_"),
        r.intensity.min(100),
        r.seed
    );
    format!("{}-{:04x}", body, checksum(&body))
}

pub fn decode(code: &str) -> Option<Recipe> {
    let (body, sum) = code.rsplit_once('-')?;
    if u16::from_str_radix(sum, 16).ok()? != checksum(body) {
        return None;
    }
    let mut it = body.splitn(4, '-');
    if it.next()? != "MORA1" {
        return None;
    }
    let preset = it.next()?.replace('_', "-");
    let intensity: u8 = it.next()?.parse().ok()?;
    let seed: u32 = it.next()?.parse().ok()?;
    if intensity > 100 || preset.is_empty() {
        return None;
    }
    Some(Recipe {
        preset,
        intensity,
        seed,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn roundtrip() {
        let r = Recipe {
            preset: "HI8 CAM".into(),
            intensity: 70,
            seed: 4707,
        };
        assert_eq!(decode(&encode(&r)), Some(r));
    }

    #[test]
    fn checksum_salah_ditolak() {
        let code = encode(&Recipe {
            preset: "VHS".into(),
            intensity: 60,
            seed: 1,
        });
        let rusak = format!("{}0", &code[..code.len() - 1]);
        assert_eq!(decode(&rusak), None);
    }
}
