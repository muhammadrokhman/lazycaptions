# 04_release - terbitkan APK

One job: gabungkan fitur yang lulus dan terbitkan APK.

## Inputs
- Working (this run): `../03_verify/output/`
- Reference (every run): `../../_shared/ci.md`

## Process
1. Berhenti jika verifikasi belum `pass`.
2. Gabungkan ke `main`, naikkan `versionCode` dan `versionName`.
3. Buat tag `v<versionName>` setelah pemilik repo menyetujui.

## Outputs
- `<versionName>.md` -> `output/` (catatan rilis dan tautan APK)

## Check
Pemilik repo memasang APK di perangkat dan memastikan fiturnya jalan.
