# lazycaptions - pintu masuk

Aplikasi Android Kotlin; hasil akhirnya APK dari GitHub Actions.

## Peta

| Lokasi | Isi |
|---|---|
| `app/`, `gradle/` | kode dan konfigurasi build (dibuat saat fitur pertama) |
| `.github/workflows/` | CI pembuat APK |
| `stages/` | alur kerja berurutan |
| `_shared/` | aturan tetap |
| `_templates/` | format kosong untuk pekerjaan baru |
| `_tools/` | skrip pemeriksa |

## Rute

| Jika | Buka | Berhenti di |
|---|---|---|
| ada ide atau fitur baru | [01_spec](stages/01_spec/CONTEXT.md) | pemeriksaan tahap itu |
| spec disetujui | [02_build](stages/02_build/CONTEXT.md) | pemeriksaan tahap itu |
| kode selesai ditulis | [03_verify](stages/03_verify/CONTEXT.md) | pemeriksaan tahap itu |
| verifikasi lulus, mau rilis | [04_release](stages/04_release/CONTEXT.md) | pemeriksaan tahap itu |
| ditanya status | `stages/*/output/` | laporkan yang ada |

## Satu aturan utama

Jangan lanjut ke tahap berikutnya sebelum pemeriksaan tahap sekarang lulus.
