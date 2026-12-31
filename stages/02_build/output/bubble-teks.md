# bubble-teks - berkas dan keputusan

- `feature/bubble/`: layanan aksesibilitas, tampilan overlay, pembaca teks, kartu di Setelan.
- `core/BubbleLogic.kt` + `BubbleLogicTest`: tahap tahan, gabung tanpa duplikat, samaran, tambah teks.
- Data dipindah dari ViewModel ke `App` supaya layanan dan layar memakai satu sumber.
- Overlay memakai View biasa dan `TYPE_ACCESSIBILITY_OVERLAY` (tanpa izin overlay tambahan).
