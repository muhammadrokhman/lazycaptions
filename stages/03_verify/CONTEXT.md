# 03_verify - buktikan lewat CI

One job: pastikan branch fitur lulus di GitHub Actions.

## Inputs
- Working (this run): `../02_build/output/`
- Reference (every run): `../../_shared/ci.md`

## Process
1. Push branch, tunggu workflow selesai.
2. Jika gagal, baca log, perbaiki, push lagi.

## Outputs
- `<slug>.check.md` -> `output/`

## Check
Baris pertama berkas itu `pass` atau `fail: <sebab>`, disertai tautan run.
