# SIGMA-PC: Sistem Inventaris Gudang & Manajemen Assembly PC

Aplikasi terminal (CLI) berbasis **Java (JDK 17+)** dan **SWI-Prolog** untuk mengelola inventaris komponen PC (CPU, Motherboard, RAM, PSU), reservasi stok, laporan margin/restock, serta penalaran kompatibilitas, rekomendasi rakitan dalam budget, dan penelusuran pengganti komponen.

## Cara Kompilasi & Menjalankan

### Windows (PowerShell)
```powershell
java -cp out sigmapc.Main
```

## Akun Login Default
| Peran | Username | Password | Hak Akses |
| :--- | :--- | :--- | :--- |
| Admin Gudang | `admin` | `password` | Penuh (kelola komponen, stok, harga beli/jual, substitusi, Prolog, laporan margin & restock) |
| Sales / Teknisi | `sales` | `password` | Lihat komponen (tanpa harga beli), reservasi stok, cek kompatibilitas & rekomendasi Prolog |