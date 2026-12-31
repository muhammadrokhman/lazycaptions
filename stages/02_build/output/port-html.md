# port-html - catatan build

- `app/`: port Compose; `core/` logika dan penyimpanan, `feature/<tab>/` layar.
- Penyimpanan: satu berkas `db.json`; cadangan kompatibel dengan versi HTML.
- Tanpa library HTTP atau JSON tambahan (`HttpURLConnection`, `org.json`).
- Hanya HTTPS yang jalan (cleartext diblokir Android).
- Pengecualian aturan: lihat [app/CONTEXT.md](../../../app/CONTEXT.md).
