# Alur kerja lazycaptions

Rencanakan, tulis, buktikan, rilis.

| Tahap | Tugas |
|---|---|
| `01_spec` | tulis spec fitur |
| `02_build` | tulis kode dan tes |
| `03_verify` | buktikan lewat CI |
| `04_release` | terbitkan APK |

## Aturan dasar

1. Satu folder, satu tugas.
2. `AGENTS.md` hanya mengarahkan, maksimal sekitar 60 baris.
3. Nomor folder menunjukkan urutan.
4. Setiap folder tahap punya `CONTEXT.md`: Inputs, Process, Outputs, Check.
5. Aturan tetap (`_shared/`) dipisah dari hasil kerja (`output/`).
6. Setiap tahap berakhir dengan satu pemeriksaan.
7. Muat hanya berkas yang dibutuhkan tahap itu (di bawah sekitar 8.000 token).
8. Teks biasa dengan tautan relatif; satu fakta disimpan di satu tempat.
9. Status dilihat dari berkas yang ada.
10. Pekerjaan baru disalin dari `_templates/`.

Aturan boleh dilanggar dengan sengaja asalkan alasannya ditulis di `CONTEXT.md` terdekat.

Satu fitur punya satu slug kebab-case yang sama di semua tahap.
