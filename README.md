# FoodLink Customer

Aplikasi Android untuk pembeli FoodLink. Server dan panelnya ada di repo `foodlink-web`.

Kotlin 2.0, Jetpack Compose, Retrofit, dan Midtrans UIKit. Minimal Android 7.0 (API 24).

## Menjalankan

Buka foldernya di Android Studio lalu tekan **Run**. Tanpa pengaturan apa pun, aplikasi memakai
server asli (`https://www.foodlinkmeal.xyz/`), jadi pesanan yang dibuat adalah pesanan sungguhan.

Untuk memakai server di laptop sendiri, jalankan `foodlink-web` dengan `php artisan serve`, lalu
tulis alamatnya di `local.properties`:

```properties
# Emulator
foodlink.baseUrl=http://10.0.2.2:8000/
```

Untuk ponsel yang tersambung kabel, pakai `http://127.0.0.1:8000/` lalu jalankan
`adb reverse tcp:8000 tcp:8000`.

Pengaturan ini hanya berlaku untuk build debug. Build release selalu memakai server asli.

## Tes

```bash
./gradlew :app:testDebugUnitTest
```

Tesnya berjalan di komputer, tanpa emulator dan tanpa server. Jawaban server ditirukan dari
rekaman di `app/src/test/resources/server`. Bila bentuk jawaban API di `foodlink-web` berubah,
perbarui rekamannya supaya tes ikut mendeteksi ketidakcocokan.

GitHub Actions menjalankan tes, lint, dan build di setiap push.

## Pembayaran

- **Total, potongan voucher, PPN, dan biaya layanan dihitung server** (`POST /api/transaksi/hitung`).
  Aplikasi hanya menampilkannya.
- Hasil dari halaman Midtrans tidak dianggap lunas. Aplikasi selalu menanyakan statusnya ke server.
- SDK Midtrans terbit dalam dua versi: build debug memakai sandbox, build release memakai produksi.
  Client key dan modenya dikirim server. Kalau mode server berbeda dengan SDK-nya, halaman bayar
  dibuka di browser (`utils/PembukaMidtrans.kt`).

## Merilis

1. Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`.
2. Pastikan versi `foodlink-web` yang dibutuhkan sudah terpasang di server.
3. Di Android Studio: **Build > Generate Signed App Bundle**. Simpan keystore di luar repo dan buat
   cadangannya; aplikasi di Play Store hanya bisa diperbarui dengan kunci yang sama.
