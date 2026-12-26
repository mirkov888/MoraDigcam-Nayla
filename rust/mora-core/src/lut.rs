//! Parser LUT .cube + sampling trilinear. Cermin parser Java di Lab.

#[derive(Debug, Clone)]
pub struct Lut {
    pub size: usize,
    pub data: Vec<[f32; 3]>, // size^3, urutan R tercepat sesuai .cube
}

pub fn parse_cube(text: &str) -> Option<Lut> {
    let mut size = 0usize;
    let mut data: Vec<[f32; 3]> = Vec::new();
    for line in text.lines() {
        let line = line.trim();
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        if let Some(rest) = line.strip_prefix("LUT_3D_SIZE") {
            size = rest.trim().parse().ok()?;
            continue;
        }
        if line.starts_with("TITLE")
            || line.starts_with("DOMAIN")
            || line.starts_with("LUT_1D")
        {
            continue;
        }
        let mut it = line.split_whitespace();
        let r: f32 = it.next()?.parse().ok()?;
        let g: f32 = it.next()?.parse().ok()?;
        let b: f32 = it.next()?.parse().ok()?;
        data.push([r, g, b]);
    }
    if size < 2 || data.len() != size * size * size {
        return None;
    }
    Some(Lut { size, data })
}

impl Lut {
    fn at(&self, r: usize, g: usize, b: usize) -> [f32; 3] {
        self.data[(b * self.size + g) * self.size + r]
    }

    /// Sample trilinear, input/output 0..=1.
    pub fn sample(&self, rgb: [f32; 3]) -> [f32; 3] {
        let n = self.size - 1;
        let mut lo = [0usize; 3];
        let mut frac = [0f32; 3];
        for i in 0..3 {
            let x = rgb[i].clamp(0.0, 1.0) * n as f32;
            lo[i] = (x.floor() as usize).min(n - 1);
            frac[i] = x - lo[i] as f32;
        }
        let mut out = [0f32; 3];
        for db in 0..2 {
            for dg in 0..2 {
                for dr in 0..2 {
                    let w = (if dr == 1 { frac[0] } else { 1.0 - frac[0] })
                        * (if dg == 1 { frac[1] } else { 1.0 - frac[1] })
                        * (if db == 1 { frac[2] } else { 1.0 - frac[2] });
                    let c = self.at(lo[0] + dr, lo[1] + dg, lo[2] + db);
                    for i in 0..3 {
                        out[i] += c[i] * w;
                    }
                }
            }
        }
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const IDENTITY2: &str = "LUT_3D_SIZE 2\n\
        0 0 0\n1 0 0\n0 1 0\n1 1 0\n0 0 1\n1 0 1\n0 1 1\n1 1 1\n";

    #[test]
    fn parse_dan_identity() {
        let lut = parse_cube(IDENTITY2).unwrap();
        let out = lut.sample([0.25, 0.5, 0.75]);
        assert!((out[0] - 0.25).abs() < 1e-5);
        assert!((out[1] - 0.5).abs() < 1e-5);
        assert!((out[2] - 0.75).abs() < 1e-5);
    }

    #[test]
    fn ukuran_salah_ditolak() {
        assert!(parse_cube("LUT_3D_SIZE 3\n0 0 0\n").is_none());
    }
}
