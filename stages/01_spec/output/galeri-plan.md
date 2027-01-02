# galeri-plan - Galeri video lokal dan plan draft

## Tujuan
Memilih video lokal, menontonnya di aplikasi, menandai, lalu memindahkan yang ditandai ke folder draft.

## Perilaku
- Dasar kode: `feat/ikon-transparansi` (1.2), belum digabung ke `main`.
- Tab bawah baru "🎬 Galeri" dengan dua sub-tab: "Galeri" (per produk, mengikuti produk aktif) dan "Plan" (global, semua produk).
- Tanpa produk aktif, sub-tab Galeri meminta memilih produk; Plan tetap bisa dibuka.
- Galeri kosong menampilkan placeholder "＋ Tambah folder" yang membuka pemilih folder Android.
- Video dalam folder itu (tanpa subfolder) tampil sebagai grid 3 kolom dengan cover potret 9:16 (dipotong di tengah), nama, dan durasi.
- Tiap produk mengingat foldernya sendiri; tanda juga tersimpan setelah aplikasi ditutup. Folder bisa diganti.
- Jika folder sudah dipilih, ada tombol "Refresh" untuk memindai ulang. Tanda pada video yang sudah tidak ada ikut dibuang.
- Ketuk item membuka pemutar di dalam aplikasi (putar, jeda, geser, tutup).
- Tombol "Tandai" pada item memasukkannya ke Plan; ketuk lagi untuk membatalkan.
- Plan menampilkan video bertanda dari semua produk beserta nama produknya, bisa diputar atau dikeluarkan.
- Tombol "Pindahkan" meminta konfirmasi (jumlah video dan folder tujuan).
- Folder induk output dipilih di tab Setelan (bebas, disarankan `shopeevideo`). Video masuk ke `{folder}/draft_{ddmmyyyy}`, tanggal saat dipindahkan.
- Pesan gagal menyebut langkah yang gagal dan bisa disalin.
- Nama yang sudah ada di tujuan diberi akhiran, tidak ditimpa.
- File asal dihapus hanya setelah pemindahan terbukti berhasil. Yang gagal tetap di Plan dan dilaporkan.

## Di luar cakupan
- Subfolder, lebih dari satu folder per produk, edit video, unggah ke Shopee, membatalkan pemindahan.

## Kriteria selesai
- [ ] Tiap produk punya folder sendiri; grid 3 kolom cover potret.
- [ ] Refresh menyamakan daftar dengan isi folder.
- [ ] Pemutar internal memutar video.
- [ ] Tanda tersimpan dan muncul di Plan global.
- [ ] Pindah hanya setelah konfirmasi, ke `draft_{ddmmyyyy}`, tanpa menimpa.
- [ ] Unit test untuk nama folder draft dan penanganan nama kembar.
- [ ] CI lulus (lint, test, assembleDebug).

## Disetujui
ya
