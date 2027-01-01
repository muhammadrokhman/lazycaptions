# rombak-ui - catatan build

Spec: [rombak-ui](../../01_spec/output/rombak-ui.md). Kode di `app/src/main/java/com/emrobinso/lazycaptions/`.

| Kriteria | Dipenuhi oleh |
|---|---|
| Tema, palet | `core/Theme.kt`, `App.kt`, `MainActivity.kt`, `res/values*/` |
| Ikon | `res/drawable/ic_*.xml`, `core/Ui.kt` |
| Aplikasi 1-6 | `feature/{produk,chat,posting,data,setelan}/`, `AndroidManifest.xml` |
| Bubble A, C, G, H | `feature/bubble/BubblePanels.kt` |
| Bubble B | `feature/bubble/FloatingPanel.kt` |
| Bubble D, E, F | `feature/bubble/BubbleService.kt`, `BubbleViews.kt` |
| Bubble I | `feature/bubble/BubbleTileService.kt` |
| Unit test | `app/src/test/.../BubbleLogicTest.kt` |

Keputusan:
- Ikon Material disalin sebagai vektor, tanpa library ikon, agar dipakai Compose dan bubble.
- Emoji pilihan pengguna (ikon file dan prompt) tetap.
- Panel yang dikecilkan dipulihkan dengan mengetuk bubble; menu baru tersedia setelah panel ditutup.
- Versi tidak dinaikkan (tahap 04).
