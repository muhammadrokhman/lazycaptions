# galeri-plan - catatan build

Spec: [galeri-plan](../../01_spec/output/galeri-plan.md). Kode di `app/src/main/java/com/emrobinso/lazycaptions/`.

| Kriteria | Dipenuhi oleh |
|---|---|
| Folder per produk, grid 3 cover potret, refresh | `feature/galeri/GaleriScreen.kt` |
| Pemutar | `feature/galeri/VideoPlayer.kt` |
| Tanda global di Plan | `core/VideoLogic.kt`, `core/Codec.kt`, `GaleriScreen.kt` |
| Pindah dengan konfirmasi | `MainViewModel.move`, `feature/galeri/VideoFiles.kt` |
| Unit test | `app/src/test/.../VideoLogicTest.kt` |

Keputusan:
- Akses folder lewat Storage Access Framework, tanpa izin penyimpanan tambahan dan tanpa library baru.
- Folder, tanda, dan akses shopeevideo tidak ikut cadangan karena URI hanya berlaku di perangkat.
- Versi tidak dinaikkan (tahap 04).
