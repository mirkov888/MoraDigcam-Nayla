# Rust core Mora RideCompUltimate

`mora-ride-core` menghitung haversine distance, bearing, average speed,
heart-rate zone, power zone, dan estimated power. Kotlin memanggilnya lewat
JNI (`MoraRustCore`) dan memakai fallback Kotlin persis bila library native
tidak tersedia, misalnya unit test JVM.

CI menjalankan `cargo test`, lalu `cargo ndk` membangun
`libmora_ride_core.so` untuk `arm64-v8a` dan `armeabi-v7a` ke
`app/src/main/jniLibs` sebelum Gradle build.
