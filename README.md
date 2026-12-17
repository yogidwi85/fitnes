# FitCheck

FitCheck melacak gerakan latihan dari kamera atau video, menampilkan sudut tubuh,
jejak titik, menghitung repetisi, dan mengekspor hasil. Halaman **Tracker swing
golf** menganalisis video swing. Preset **Plank samping**
menampilkan garis tubuh, posisi pinggul dan siku, ekstensi lutut, durasi posisi
stabil, serta grafik penyimpangan pinggul. Metrik plank adalah perkiraan 2D untuk
umpan balik, bukan penilaian medis.

## Jalankan sebagai PWA

Gunakan HTTPS atau localhost dan izinkan akses kamera. MediaPipe dimuat dari CDN,
jadi koneksi internet diperlukan. Pilih gerakan lalu tekan **Mulai**.

Workflow **Deploy FitCheck PWA** menerbitkan aplikasi ke GitHub Pages setelah
perubahan masuk ke `main`. Aktifkan GitHub Pages dengan sumber **GitHub Actions**
di pengaturan repository. Tautan ke halaman golf dan plank ada di bagian atas
aplikasi. Keduanya memuat MediaPipe dari CDN, jadi perlu koneksi internet.

## Unduh APK Android

APK debug dibuat oleh GitHub Actions. Pada tab **Actions**, buka run terbaru
**Build FitCheck**, lalu unduh artifact `fitcheck-android-apk`. Push tag versi
seperti `v1.0.0` untuk melampirkan APK pada GitHub Release.

## Build lokal

Prasyarat: Node.js 20+, JDK 21, dan Android SDK (platform 35).

```sh
npm ci
npm run android:sync
cd android
./gradlew assembleDebug
```

APK tersedia di `android/app/build/outputs/apk/debug/app-debug.apk`.
