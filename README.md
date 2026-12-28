# Multi Akun AI Agen

Satu aplikasi Android berisi ruang akun terpisah untuk layanan
AI agen berbasis web (muse.ai). Setiap ruang punya cookie dan
penyimpanan loginnya sendiri, jadi berpindah akun tidak perlu
keluar-masuk browser. Nama akun bawaan Akun 1, Akun 2, dan seterusnya,
dan bisa diedit pengguna; layar awal menampilkan 4 akun dengan tombol
"Tambahkan akun lagi".

**Versi Beta (0.25-beta): 5 akun.** Ruang yang bisa dibuka dibatasi
5 dulu supaya ringan di HP kelas menengah ke bawah. Kapasitas yang
lebih besar dibuka menyusul sesudah beta terbukti ringan dan stabil;
belum ada janji jumlah atau tanggalnya.

Ini aplikasi **tidak resmi, bukan dari Meta**. Ikonnya buatan sendiri.

## Keamanan, dinyatakan jujur

- Setiap akun berjalan di proses sendiri dengan folder data WebView
  terpisah (`WebView.setDataDirectorySuffix` sebelum WebView dibuat),
  jadi sesi login antar akun tidak tercampur.
- Ada jembatan JavaScript yang sempit khusus unduhan berkas dari chat:
  hanya menerima dari host muse.ai, nama berkas dibersihkan, ukuran
  dibatasi, dan pengguna wajib menyetujui dialog konfirmasi native
  (nama + ukuran) sebelum berkas ditulis ke folder Download publik.
  Tidak ada fungsi jembatan lain.
- Tautan https di luar host layanan dan host login resmi dibuka di
  browser sistem, bukan di dalam ruang akun. Skema `intent://` ditolak.
- Host halaman yang sedang tampil selalu terlihat di pegangan kecil
  di atas layar, supaya pengguna bisa memeriksa domain saat login.
- Izin hanya `INTERNET`. Tanpa analitik, tanpa telemetri, tanpa
  library pihak ketiga, backup mati, lalu lintas cleartext mati.
- Sifat aplikasi WebView: secara teknis aplikasi bisa melihat apa yang
  diketik di dalamnya. Karena itu kode sumbernya terbuka untuk
  diperiksa, dan kata sandi hanya dimasukkan di halaman resmi layanan.
  Sesi login tersimpan di perangkat; siapa pun yang memegang perangkat
  dalam keadaan terbuka bisa membuka akun-akunnya; kunci PIN memang
  sengaja belum dipasang di beta ini supaya gonta-ganti akun tetap
  mudah. Tombol **Keluar** di bilah akun menghapus sesi akun itu saja
  (cookie dan penyimpanan ruangnya), akun lain tidak tersentuh.
  Menghapus semua data aplikasi di pengaturan Android menghapus
  semua sesi.
- Notifikasi push tidak ada. Android saja.

## Donasi

Aplikasi ini gratis. Di layar awal ada tombol
"Traktir kopi untuk pengembang" yang sukarela: Saweria, QR DANA,
dan alamat ETH khusus donasi. Di versi publik tujuan donasi terkunci
dan tidak bisa diubah pengunduh.

## Cara instal

1. Unduh berkas APK dari halaman Release resmi.
2. Ketuk berkasnya, izinkan "instal aplikasi dari sumber ini" hanya
   untuk aplikasi yang membuka berkas.
3. Ketuk Instal. Android 9 ke atas.

## Membangun dari sumber

Build manual tanpa Gradle: aapt2, javac, d8, zipalign, apksigner.
Lihat `build.sh` (versi pemilik) dan `build-publik.sh` (versi publik,
donasi terkunci). Kunci penandatangan rilis tidak disertakan.

Sidik jari sertifikat penandatangan rilis resmi (SHA-256):
`D5:57:A8:5C:8E:60:02:98:5A:58:C3:E4:83:C7:DB:2B:AF:1B:5B:EF:0D:06:C4:15:7E:3D:CD:92:5C:0D:0F:05`

APK yang ditandatangani sertifikat lain bukan rilis resmi, walau nama
dan tampilannya sama.
