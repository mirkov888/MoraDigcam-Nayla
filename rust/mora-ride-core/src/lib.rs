//! Mora RideCompUltimate Rust core: geodesy, speed, zones, and estimated power.
//! No external crates, so CI only needs rustc/cargo and the Android NDK linker.

const EARTH_RADIUS_M: f64 = 6_371_000.0;

pub fn distance_m(lat1_deg: f64, lon1_deg: f64, lat2_deg: f64, lon2_deg: f64) -> f64 {
    if ![lat1_deg, lon1_deg, lat2_deg, lon2_deg].iter().all(|v| v.is_finite()) {
        return f64::NAN;
    }
    let lat1 = lat1_deg.to_radians();
    let lat2 = lat2_deg.to_radians();
    let d_lat = lat2 - lat1;
    let d_lon = (lon2_deg - lon1_deg).to_radians();
    let sin_lat = (d_lat * 0.5).sin();
    let sin_lon = (d_lon * 0.5).sin();
    let h = sin_lat * sin_lat + lat1.cos() * lat2.cos() * sin_lon * sin_lon;
    2.0 * EARTH_RADIUS_M * h.sqrt().min(1.0).asin()
}

pub fn bearing_deg(lat1_deg: f64, lon1_deg: f64, lat2_deg: f64, lon2_deg: f64) -> f64 {
    if ![lat1_deg, lon1_deg, lat2_deg, lon2_deg].iter().all(|v| v.is_finite()) {
        return f64::NAN;
    }
    let lat1 = lat1_deg.to_radians();
    let lat2 = lat2_deg.to_radians();
    let d_lon = (lon2_deg - lon1_deg).to_radians();
    let y = d_lon.sin() * lat2.cos();
    let x = lat1.cos() * lat2.sin() - lat1.sin() * lat2.cos() * d_lon.cos();
    (y.atan2(x).to_degrees() + 360.0) % 360.0
}

pub fn average_speed_mps(distance_m: f64, moving_ms: i64) -> f64 {
    if !distance_m.is_finite() || distance_m < 0.0 || moving_ms <= 0 {
        return f64::NAN;
    }
    distance_m * 1000.0 / moving_ms as f64
}

fn zone(value: i32, reference: i32, upper: &[f64], upper_inclusive: bool) -> i32 {
    if reference <= 0 {
        return -1;
    }
    let percent = value as f64 * 100.0 / reference as f64;
    for (index, bound) in upper.iter().enumerate() {
        if (upper_inclusive && percent <= *bound) || (!upper_inclusive && percent < *bound) {
            return index as i32 + 1;
        }
    }
    upper.len() as i32 + 1
}

pub fn heart_rate_zone(bpm: i32, hr_max: i32) -> i32 {
    zone(bpm, hr_max, &[60.0, 70.0, 80.0, 90.0], false)
}

pub fn power_zone(watts: i32, ftp: i32) -> i32 {
    zone(watts, ftp, &[55.0, 75.0, 90.0, 105.0, 120.0, 150.0], true)
}

/// Estimated cycling power, mirroring the Kotlin physics model exactly.
/// surface: 0 road, 1 gravel. position: 0 tops, 1 hoods, 2 drops.
pub fn estimated_power_w(
    total_mass_kg: f64,
    speed_mps: f64,
    acceleration_mps2: f64,
    grade_percent: f64,
    surface: i32,
    position: i32,
    air_density_kg_m3: f64,
) -> f64 {
    if ![total_mass_kg, speed_mps, acceleration_mps2, grade_percent, air_density_kg_m3]
        .iter().all(|v| v.is_finite())
    {
        return f64::NAN;
    }
    let theta = (grade_percent / 100.0).atan();
    let crr = if surface == 1 { 0.008 } else { 0.005 };
    let cda = match position {
        0 => 0.40,
        2 => 0.27,
        _ => 0.32,
    };
    let weight = total_mass_kg * 9.81;
    let rolling = crr * weight * theta.cos();
    let gravity = weight * theta.sin();
    let aero = 0.5 * air_density_kg_m3 * cda * speed_mps * speed_mps;
    let acceleration = total_mass_kg * acceleration_mps2;
    ((rolling + gravity + aero + acceleration) * speed_mps / 0.97).max(0.0)
}

// JNI exports for com.ridecomp.core.engine.rust.MoraRustCore.
// Primitive-only signatures, so no JNIEnv array/string handling is needed.
#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativeDistanceM(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    lat1: f64, lon1: f64, lat2: f64, lon2: f64,
) -> f64 { distance_m(lat1, lon1, lat2, lon2) }

#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativeBearingDeg(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    lat1: f64, lon1: f64, lat2: f64, lon2: f64,
) -> f64 { bearing_deg(lat1, lon1, lat2, lon2) }

#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativeAverageSpeedMps(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    distance: f64, moving_ms: i64,
) -> f64 { average_speed_mps(distance, moving_ms) }

#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativeHeartRateZone(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    bpm: i32, hr_max: i32,
) -> i32 { heart_rate_zone(bpm, hr_max) }

#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativePowerZone(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    watts: i32, ftp: i32,
) -> i32 { power_zone(watts, ftp) }

#[no_mangle]
pub extern "system" fn Java_com_ridecomp_core_engine_rust_MoraRustCore_nativeEstimatedPowerW(
    _env: *mut core::ffi::c_void,
    _this: *mut core::ffi::c_void,
    mass: f64, speed: f64, accel: f64, grade: f64, surface: i32, position: i32, density: f64,
) -> f64 { estimated_power_w(mass, speed, accel, grade, surface, position, density) }

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn distance_and_bearing() {
        let d = distance_m(0.0, 0.0, 0.0, 1.0);
        assert!((d - 111_194.93).abs() < 1.0, "{d}");
        assert!((bearing_deg(0.0, 0.0, 1.0, 0.0)).abs() < 0.001);
        assert!((bearing_deg(0.0, 0.0, 0.0, 1.0) - 90.0).abs() < 0.001);
        assert!(distance_m(f64::NAN, 0.0, 0.0, 0.0).is_nan());
    }

    #[test]
    fn speed_and_zones() {
        assert_eq!(average_speed_mps(1000.0, 200_000), 5.0);
        assert!(average_speed_mps(1000.0, 0).is_nan());
        assert_eq!(heart_rate_zone(119, 200), 1);
        assert_eq!(heart_rate_zone(120, 200), 2);
        assert_eq!(heart_rate_zone(190, 200), 5);
        assert_eq!(power_zone(110, 200), 1);
        assert_eq!(power_zone(111, 200), 2);
        assert_eq!(power_zone(400, 200), 7);
        assert_eq!(power_zone(100, 0), -1);
    }

    #[test]
    fn estimated_power_flat_and_climb() {
        let flat = estimated_power_w(80.0, 8.0, 0.0, 0.0, 0, 1, 1.16);
        assert!(flat > 80.0 && flat < 140.0, "{flat}");
        let climb = estimated_power_w(80.0, 8.0, 0.0, 5.0, 0, 1, 1.16);
        assert!(climb > flat + 250.0, "{climb}");
        assert_eq!(estimated_power_w(80.0, 0.0, 0.0, 0.0, 0, 1, 1.16), 0.0);
    }
}
