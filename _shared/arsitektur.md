# Arsitektur

- UI Jetpack Compose, pola MVVM dengan aliran data satu arah.
- Satu modul `app` dulu; pecah modul hanya bila sudah terasa perlu.
- Paket per fitur: `feature/<nama>/`, kode bersama di `core/`.
- Lapisan: `ui` -> `domain` (opsional) -> `data`. `ui` tidak mengakses jaringan atau database langsung.
- Build memakai Gradle Kotlin DSL; semua versi di `gradle/libs.versions.toml`.
- Gradle wrapper wajib di-commit.

## Identitas build

`applicationId` = `com.emrobinso.lazycaptions`, `minSdk` 26, `targetSdk` 35.
