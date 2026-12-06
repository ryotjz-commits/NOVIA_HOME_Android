# NOVIA HOME Universal - UI Premium Update

## Perubahan
- Navigasi bawah diganti menjadi side navigation drawer yang dibuka dari ikon menu di app bar.
- Gaya antarmuka diperhalus dengan sudut kartu lebih membulat, elevasi lembut, dan hierarki teks yang lebih jelas.
- Dashboard mempertahankan grid responsif.
- Kartu komponen sekarang memiliki tiga tingkat ukuran: kecil (setengah lebar), tinggi (setengah lebar dengan ruang vertikal lebih besar), dan lebar (selebar area dashboard).
- Tekan ikon rasio/aspect pada kartu untuk mengganti ukuran. Ukuran disimpan pada konfigurasi komponen.
- Tahan kartu lalu tarik ke atas/bawah untuk mengubah urutan. Urutan tersimpan pada dashboard perangkat terkait.
- Data ukuran baru kompatibel dengan komponen lama: data yang belum memiliki field `size` otomatis memakai ukuran kecil.

## Catatan
- Tidak ada perubahan firmware ESP32 atau endpoint API NOVIA.
- Fitur kontrol relay dan polling status tetap menggunakan alur API sebelumnya.
- Kompilasi Android perlu diverifikasi melalui GitHub Actions project pengguna.
