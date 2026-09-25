# Combiner Intro App

Aplikasi Android sederhana: **Video Intro + Video Utama (di-loop) + Lagu**,
otomatis dipotong sesuai durasi lagu.

## Alur kerja aplikasi
1. Pilih **Video Intro**, **Video Utama**, dan **Lagu**.
2. Tekan **Export**.
3. App akan:
   - Menghitung `durasi_loop = durasi_lagu - durasi_intro`
   - Meloop Video Utama sepanjang `durasi_loop`
   - Menyambung Intro + Video Utama yang sudah di-loop
   - Menempelkan Lagu di atas video gabungan
4. Hasil tersimpan di folder file eksternal aplikasi (`Android/data/com.example.combinerintro/files/hasil_final.mp4`).

## Cara build
1. Buka folder ini di **Android Studio** (versi terbaru, Giraffe/Koala ke atas).
2. Biarkan Gradle sync otomatis (butuh koneksi internet untuk unduh dependency).
3. Sambungkan HP Android (atau emulator) lalu tekan **Run**.

## Catatan penting soal FFmpeg-Kit
Library `com.arthenica:ffmpeg-kit-full` yang dipakai di `app/build.gradle.kts`
sudah **tidak lagi di-update** oleh pembuatnya sejak awal 2025 (dihentikan karena
alasan pribadi/pendanaan). Rilis terakhirnya biasanya **masih bisa dipakai**
untuk proyek pribadi seperti ini, tapi kalau saat kamu build ternyata
dependency-nya sudah hilang dari Maven Central, cari salah satu **fork aktif**
di GitHub yang meneruskan proyek FFmpeg-Kit (banyak komunitas yang membuat
fork-nya), lalu ganti baris dependency-nya.

## Kalau mau dikembangkan lagi
- Tambah pilihan posisi intro (di awal saja / di awal & akhir)
- Tambah preview sebelum export (pakai `ExoPlayer`)
- Tambah pilihan resolusi/kompresi output
- Simpan histori file yang pernah diproses
