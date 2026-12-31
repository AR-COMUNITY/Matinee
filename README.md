# Matinee

Pemutar video Android untuk file di HP dan link online (HLS dan MP4). Tanpa akun, tanpa iklan, tanpa analitik.

## Fitur

- **Video di HP:** daftar terbaru, folder, favorit, pencarian, dan urutan
- **Link online:** tempel atau bagikan link, tambah header khusus, simpan untuk nanti
- **Unduhan:** simpan video MP4 dan HLS dari link untuk ditonton tanpa internet, dengan pilihan kualitas, audio, dan subtitle
- **Cadangan:** simpan link, riwayat, dan favorit ke file, dengan sandi kalau mau, lalu pulihkan lagi
- **Lanjut nonton:** posisi terakhir diingat, dengan pilihan mulai dari awal
- **Pemutar:** gestur, kunci layar, kecepatan 0,5x sampai 2x, tahan layar untuk 2x, pilihan kualitas, audio, dan subtitle
- **Waktu subtitle** bisa digeser sampai 30 detik lebih cepat atau lebih lambat
- **Timer tidur** 15, 30, atau 60 menit
- **Subtitle dari file:** SRT, VTT, dan ASS (ASS tampil sebagai teks biasa)
- **Gambar dalam gambar** dan **audio latar belakang**
- **Riwayat** yang bisa dihapus atau dijeda

Matinee hanya memutar dan mengunduh video tanpa perlindungan DRM dan tidak menyediakan sumber video apa pun.

## Kebutuhan

- HP dengan Android 8.0 (API 26) atau lebih baru
- Untuk build: JDK 17 atau lebih baru dan Android SDK 37.2

## Build

```
./gradlew assembleDebug                       # APK untuk mencoba
./gradlew testDebugUnitTest lintDebug         # tes dan lint
./gradlew assembleRelease                     # APK rilis
```

APK ada di `app/build/outputs/apk/`.

### Tanda tangan rilis

Tanpa langkah ini, APK rilis tidak ditandatangani dan tidak bisa dipasang.

1. Buat keystore di komputermu sendiri, di luar folder project. Perintah ini akan menanyakan sandinya:

   ```
   keytool -genkeypair -v -keystore matinee-release.jks -alias matinee -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Buat file `keystore.properties` di folder utama project:

   ```
   storeFile=/lokasi/ke/matinee-release.jks
   storePassword=...
   keyAlias=matinee
   keyPassword=...
   ```

3. Jalankan `./gradlew assembleRelease`.

`keystore.properties` dan file keystore tidak ikut masuk ke git. **Cadangkan keystore dan sandinya di tempat aman.** Kalau hilang, versi baru tidak bisa dipasang di atas versi lama, dan data di aplikasi ikut hilang saat dipasang ulang.

## Privasi

Semua data tetap di HP kamu:

- Riwayat, posisi terakhir, favorit, link tersimpan, dan header disimpan di database aplikasi. Database ini tidak ikut cadangan cloud, tapi ikut kalau kamu memindahkan data langsung ke HP baru.
- File cadangan hanya dibuat saat kamu memintanya, di tempat yang kamu pilih. Isinya termasuk link, token, dan header, jadi pakai sandi kalau filenya disimpan di tempat yang bisa dibuka orang lain. Sandi yang lupa tidak bisa dipulihkan.
- Unduhan disimpan di folder pribadi aplikasi dan tidak muncul di galeri. Unduhan, link, dan header-nya tidak ikut cadangan cloud maupun pemindahan ke HP baru, dan hilang kalau aplikasi dihapus.
- Setelan seperti ukuran subtitle bisa ikut cadangan Android.
- Matinee tidak punya server dan tidak mengirim data pemakaian.
- Koneksi internet hanya dipakai saat kamu memutar, mengecek, atau mengunduh link, dan hanya ke server di link itu. Server tersebut bisa melihat alamat IP kamu dan header yang kamu isi.
- Link `http://` tidak terenkripsi, jadi jaringan yang kamu pakai bisa melihat isinya.
- Izin video hanya dipakai untuk menampilkan, memutar, membagikan, dan menghapus video atas perintahmu.

## Dokumen project

`CLAUDE.md` berisi aturan kerja, `DESIGN.md` desain, `PROGRESS.md` catatan dan keputusan, `prompts/` brief tiap phase, dan `ui-reference/` mockup.

Lisensi font dan ikon ada di `app/src/main/assets/licenses`.
