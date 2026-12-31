# Prompt Kit: Matinee

App pemutar video lokal dan online (HLS / MP4). Kotlin, Jetpack Compose, Media3.

## Cara pakai

1. Buat folder project kosong, lalu salin semua isi kit ini ke dalamnya.
2. Nama app dan package sudah diisi di `CLAUDE.md`. Kalau mau ganti, lakukan sebelum Phase 01.
3. Jalankan Claude Code di folder itu, lalu kirim: `Read prompts/01-foundation.md and execute it.`
4. Setelah selesai, tes di HP pakai daftar "Acceptance" di file phase itu.
5. Kalau lolos, commit, buka sesi baru, lanjut ke phase berikutnya.

Satu phase per sesi. Jangan lompat phase.

## Urutan

| Phase | Isi | Hasil yang bisa dites |
|---|---|---|
| 01 | Fondasi, tema, navigasi | App kebuka dengan 3 tab |
| 02 | Player inti | Bisa muter file, MP4, dan HLS |
| 03 | Library lokal | Video di HP muncul dan bisa diputar |
| 04 | Online dan link tersimpan | Tempel link, putar, simpan |
| 05 | Gesture, track, PiP, background | Player lengkap |
| 06 | Riwayat, favorit, polish, rilis | APK release |
| 07 | Download dari URL | Dikerjakan setelah rilis awal |

## Isi

- `CLAUDE.md`: konteks dan aturan, dibaca otomatis oleh Claude Code
- `DESIGN.md`: warna, tipografi, dan aturan tiap layar
- `PROGRESS.md`: catatan antar sesi, diisi oleh Claude Code
- `ui-reference/`: screenshot dan sumber HTML mockup
