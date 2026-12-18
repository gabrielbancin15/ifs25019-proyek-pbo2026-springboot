# SidakDel — Sistem Informasi Disiplin dan Kebersihan Asrama IT Del

SidakDel dikembangkan dari fondasi proyek P6 Spring Boot + Vaadin yang diberikan. Struktur arsitektur, autentikasi, PostgreSQL, dan Maven tetap dipakai.

## Teknologi
- Java 25, Spring Boot 4.1.2, Vaadin 25.3.4
- PostgreSQL melalui Spring JDBC
- Maven Wrapper

## Role
- `ADMIN` ditampilkan sebagai **Pembina Asrama**.
- `USER` ditampilkan sebagai **Mahasiswa**.

Akun Pembina Asrama dibuat dari `ROOT_USERNAME` dan `ROOT_PASSWORD` di `.env`. Akun registrasi biasa menjadi Mahasiswa.

## Fitur yang sudah tersedia
- Dashboard ringkasan untuk Pembina Asrama dan Mahasiswa.
- Pencatatan demerit **INDIVIDU** dan **KAMAR** secara terpisah.
- Tahapan: Peringatan 1, Peringatan 2, Demerit Kuning, Demerit Merah. Hitungan naik berdasarkan target dan kategori yang sama.
- Evaluasi status oleh Pembina Asrama. Perubahan menyimpan status lama, status baru, alasan, pelaku, dan waktu di tabel riwayat.
- Inspeksi kebersihan kamar.
- Pengawasan kantin: laporan temuan dan status tindak lanjut.
- Pengaduan/banding mahasiswa dan keputusan Pembina Asrama.
- SidakDel AI: chatbot aturan dan analisis agregat. Jika `OPENAI_ENDPOINT`, `OPENAI_KEY`, dan `OPENAI_MODEL` valid, sistem memakai API OpenAI-compatible. Jika belum tersedia atau gagal dihubungi, sistem memakai jawaban panduan lokal. AI tidak mengubah status demerit otomatis.
- Hak akses tampilan dibedakan menurut role; Mahasiswa hanya melihat catatan individu yang dihubungkan dengan username miliknya.

## Menjalankan di Windows
1. Pastikan JDK **25** dan PostgreSQL terpasang.
2. Buat database, misalnya `sidakdel`:
   `psql -U postgres -c "CREATE DATABASE sidakdel;"`
3. Salin `.env.example` menjadi `.env`, lalu sesuaikan username/password PostgreSQL dan kredensial Pembina Asrama.
4. Jalankan `mvnw.cmd spring-boot:run`.
5. Buka `http://localhost:8080`.

Tabel SidakDel dibuat otomatis saat aplikasi tersambung ke database. Tabel akun pengguna tetap menggunakan skema autentikasi bawaan proyek P6.

## Konfigurasi
`.env.example` berisi contoh konfigurasi. Jangan mengunggah file `.env` berisi password atau API key ke repository publik.

## Catatan batasan versi ini
- Basis aturan chatbot masih berupa panduan awal yang ditanamkan di aplikasi. Masukkan peraturan resmi asrama/kantin sebelum digunakan sebagai sumber jawaban operasional.
- AI generatif memerlukan endpoint dan API key yang valid di `.env`. Pertanyaan pengguna dan ringkasan agregat yang tidak memuat identitas dikirim ke penyedia AI tersebut. Jangan memasukkan data pribadi ke chatbot.
- Master data mahasiswa/kamar, notifikasi otomatis, dan unggah foto bukti inspeksi belum dibangun pada versi awal ini.
- Kebijakan eskalasi saat ini menghitung pengulangan pada target dan kategori yang sama; sesuaikan dengan peraturan resmi sebelum produksi.
