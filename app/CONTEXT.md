# app - kode aplikasi

Aturan yang sengaja dilanggar di sini:

- Teks UI ditulis langsung di kode, bukan `strings.xml`: hasil port satu bahasa dari HTML. Pindahkan bila butuh bahasa kedua.
- Satu ViewModel untuk semua layar, karena datanya satu dokumen (sama seperti versi HTML).
- Penandaan memakai keystore debug publik dari repo Overlay Calc (bukan GitHub Secrets), atas permintaan pemilik: sertifikatnya harus sama agar dikenali Brankas. Diambil CI, tidak di-commit.
