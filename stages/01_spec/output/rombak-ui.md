# rombak-ui - tema, ikon, UI aplikasi, bubble dan panel

Acuan: `main` 2c9764d.

## Tujuan
Tampilan satu palet oranye yang mendukung mode gelap, layar aplikasi lebih ringkas, dan bubble lebih berguna.

## Perilaku

### Tema dan ikon
- Setelan punya pilihan Sistem/Terang/Gelap (bawaan Sistem), berlaku untuk aplikasi, bubble, panel, dan area pilih.
- Satu palet oranye, semua peran warna diisi sehingga ungu/biru bawaan tidak muncul.
- Dibuka di mode gelap tanpa kedip putih. Batas: di bawah Android 12, jendela pembuka mengikuti tema sistem, jadi pilihan Gelap di sistem terang bisa terlihat terang sesaat.
- Emoji di navigasi, tombol, dan bubble diganti ikon Material berlabel. Emoji pilihan pengguna untuk file dan prompt (data) tetap.
- Ikon peluncur memakai palet yang sama.

### Aplikasi
1. Grid: produk bergambar menampilkan nama dan menu ⋮.
2. Chat: lampiran dibuka dari tombol di samping kolom pesan (lembar bawah berisi pilihan file).
3. Daftar produk: ubah gambar, hapus gambar, ubah nama, hapus masuk menu ⋮.
4. Caption: ketuk kartu membuka detail; "Simpan otomatis dari chat" pindah ke Setelan.
5. Racik link, prompt, editor file, dan detail caption memakai layar penuh. Konfirmasi dan form satu kolom tetap dialog.
6. Label layanan aksesibilitas di Setelan Android mengikuti nama aplikasi.

### Bubble dan panel
- A. Menu bubble membuka panel untuk menyalin caption dan racikan link produk terpilih.
- B. Panel bisa digeser, diubah ukurannya dari sudut, dan dikecilkan jadi bubble.
- C. Batal/kembali pada hasil yang belum disimpan meminta konfirmasi; draf terakhir bisa dibuka lagi dari menu, juga setelah layanan dimulai ulang.
- D. Posisi bubble dan panel diingat; ukuran bubble Kecil/Sedang/Besar di Setelan; bubble memudar setelah 3 detik diam.
- E. Menu berisi ikon, judul, dan keterangan.
- F. Ketuk pilih: Pilih semua dan Reset. Kotak area: Ulangi kotak sebelum lanjut.
- G. Simpan: pilih produk, file berupa chip, Urungkan setelah tersimpan.
- H. "Kirim ke Chat" membuka Chat produk terpilih dengan teks mengisi kolom pesan, tidak langsung dikirim.
- I. Tile Quick Settings menyalakan/mematikan bubble; bila izin aksesibilitas belum aktif, membuka setelannya.

## Di luar cakupan
OCR, sinkronisasi, signing rilis, menaikkan versi dan tag (tahap 04).

## Kriteria selesai
- [ ] CI lulus
- [ ] Unit test untuk logika baru (pilihan tema, jepit posisi/ukuran panel, draf, urungkan simpan)
- [ ] Perilaku di atas jalan di perangkat

## Disetujui
ya (disetujui pemilik lewat chat, 2027-01-01)
