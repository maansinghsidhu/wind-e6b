# Kebijakan Privasi — WindE6B

**Tanggal Berlaku:** 28 Desember 2026  
**Pengembang:** Northfield Software LTD (Maani Singh)  
**Alamat:** 89 Queens Head Road, Birmingham, UK  
**Kontak:** maanindersinghsidhu@gmail.com  

## 1. Operasi Offline-First &amp; Penyimpanan Lokal
WindE6B melakukan semua perhitungan segitiga angin E6B, dekomposisi angin samping landasan, matematika ketinggian kepadatan/tekanan ISA, dan dekode METAR/TAF ICAO 100% secara lokal di perangkat Anda. Profil pesawat, leg navlog, dan riwayat METAR yang didekode disimpan dalam database Room lokal dan preferensi DataStore di perangkat Anda.

## 2. Sinkronisasi Awan Opsional &amp; Masuk Google
Masuk dengan Google bersifat opsional. Jika Anda memilih untuk masuk guna menyinkronkan profil pesawat dan navlog di berbagai perangkat, WindE6B menggunakan Google Credential Manager dan Autentikasi Firebase (tenant Identity Platform `wind-e6b-arzxg`) untuk menyimpan catatan perencanaan penerbangan Anda yang disinkronkan hanya di jalur Cloud Firestore pribadi Anda (`/users/{uid}/...`).

## 3. Penyuluh Pra-Penerbangan AI Opsional
Saat Anda memicu Penyuluh Lisan Pemeriksaan &amp; Cuaca Pra-Penerbangan AI Pro, string METAR/TAF dan ringkasan rute yang Anda tempel dikirim ke Logika AI Firebase (`gemini-2.5-flash`) semata-mata untuk menghasilkan ringkasan risiko cuaca dan pertanyaan persiapan lisan Anda. Tidak ada pengenal pribadi atau telemetri lokasi yang ditransmisikan.

## 4. Izin &amp; Iklan
WindE6B meminta nol izin runtime sensitif (tanpa lokasi, kamera, mikrofon, atau akses kontak) dan menampilkan nol iklan atau pelacak iklan pihak ketiga.

## 5. Penghapusan Data
Anda dapat menghapus leg dan profil lokal kapan saja di dalam aplikasi, keluar di Pengaturan, atau meminta penghapusan data awan yang disinkronkan dengan menghubungi `maanindersinghsidhu@gmail.com`.
