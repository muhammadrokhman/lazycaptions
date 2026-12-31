# port-html - versi Android native dari caption-generator.html

## Tujuan
Semua fitur "Shopee Post Asisten (Lite)" tersedia sebagai aplikasi Kotlin/Compose, tanpa WebView.

## Perilaku
- Tab Produk, Data, Chat, Posting, Setelan.
- Produk: list/grid, gambar, ubah, hapus, cadangkan/pulihkan (format JSON sama dengan versi HTML).
- Data: file .md lokal/global beserta ikon dan impor/unduh, prompt (favorit maks 3), bank link.
- Chat: sesi per produk, lampiran, API kompatibel OpenAI, kartu caption.
- Posting: caption berstatus dan racikan maksimal 6 link.
- Setelan: penyedia bawaan dan custom, tes koneksi.

## Di luar cakupan
Efek kaca (blur), signing rilis, migrasi API key dari versi HTML.

## Kriteria selesai
- [x] CI lulus (lint, unit test, assembleDebug)
- [ ] Fitur di atas jalan di perangkat

## Disetujui
belum dibaca; dikerjakan atas permintaan langsung pemilik repo di chat
