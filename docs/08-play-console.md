# Persiapan pengujian internal Play Console

Identitas rilis: `com.tioantawibawa.mitrapemberdaya`, versi `0.2.1-pilot`, versionCode `3`, target SDK `36`.
Namespace Kotlin tetap dipertahankan; applicationId dan otoritas FileProvider menggunakan identitas rilis baru. APK lama dengan ID `id.bri.mitrapemberdaya` adalah aplikasi berbeda dan datanya tidak otomatis pindah.

Tanpa `mitraApiUrl`, bundle berjalan dalam mode data simulasi offline. Belum ada host layanan produksi. Paket ini untuk pengujian internal, bukan penggunaan data debitur nyata.

## Build

```bash
./gradlew testDebugUnitTest bundleRelease
```

Hasil: `app/build/outputs/bundle/release/app-release.aab`. Secara default belum ditandatangani, sehingga **belum bisa diunggah sebagai rilis Play**. Artefak CI juga dilabeli UNSIGNED.

## Penandatanganan

Jika aplikasi ini pernah mendapat rilis, gunakan upload key yang telah terdaftar di Play Console. Jika belum, upload key pertama harus dibuat dan dicadangkan secara aman oleh pemilik akun. Jangan memakai debug key dan jangan menyimpan private key/password dalam repository atau chat.

Sediakan melalui environment lokal atau CI secrets:

- `MITRA_UPLOAD_STORE_FILE`: lokasi keystore lokal
- `MITRA_UPLOAD_STORE_PASSWORD`: password keystore
- `MITRA_UPLOAD_KEY_ALIAS`: alias upload key
- `MITRA_UPLOAD_KEY_PASSWORD`: password key

Kemudian jalankan `./gradlew bundleRelease`. Keempat nilai harus lengkap; konfigurasi sebagian akan ditolak. Untuk build dengan private key melalui environment, nonaktifkan configuration cache (`--no-configuration-cache`) agar konfigurasi penandatanganan tidak tertinggal di cache build.

Verifikasi tanda tangan memakai `jarsigner -verify -strict app/build/outputs/bundle/release/app-release.aab`; pemeriksaan sertifikat self-signed dapat memberi peringatan, tetapi arsip harus memiliki signature upload key dan tidak boleh memakai sertifikat debug.

## Console

Aplikasi yang ditetapkan pengguna: developer `8543512099716889354`, app `4974303918053580126`.

1. Masuk memakai akun yang memiliki akses ke aplikasi tersebut.
2. Periksa apakah upload key/Play App Signing sudah pernah ditetapkan.
3. Siapkan rilis Pengujian internal, unggah bundle bertanda tangan, lalu periksa semua pesan validasi Console.
4. Tambahkan email tester dan isi catatan rilis dalam Bahasa Indonesia.
5. Periksa deklarasi aplikasi sesuai fungsi dan pengolahan data yang benar-benar berjalan. Jangan menyatakan data tidak dikumpulkan untuk build server yang mengirim koordinat/data usaha.
6. Jalankan pengujian internal dan bagikan tautan opt-in setelah rilis tersedia. Penerbitan produksi memerlukan pengaturan listing, kebijakan privasi dan deklarasi lain yang diminta Console, serta uji penerimaan dan pekerjaan keamanan yang tercantum di panduan pilot.

Status persiapan berkas bukan bukti aplikasi sudah disubmit, diterima, atau diterbitkan oleh Google Play.
