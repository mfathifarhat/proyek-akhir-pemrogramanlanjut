f# SIGAP-PC: Sistem Manajemen Gudang Toko Komputer dan Rekomendasi Rakitan PC

## Cara menjalankan
Syarat: JDK 11 atau lebih baru dan SWI-Prolog (`swipl` ada di PATH).

- GUI: `./run.sh` (Windows: `run.bat`)
- Uji skenario tanpa GUI: `./demo.sh`
- Jika swipl tidak ada di PATH: `java -Dswipl="C:\Program Files\swipl\bin\swipl.exe" -cp out sigma_pc.Main`

Akun contoh: `admin / admin123` (Admin Gudang), `teknisi / teknisi123` (Teknisi Rakit).

## Struktur (satu paket = satu tanggung jawab)
| Paket | Isi | Peran |
|---|---|---|
| `model` | Component (abstract) + Cpu/Motherboard/Ram/Psu, PrologExportable, User (abstract) + Admin/Teknisi, AssemblyOrder | Data dan aturan objek |
| `exception` | InsufficientStock, InvalidInput, AccessDenied, Prolog | Kesalahan domain |
| `repository` | Repository<T> (Map generik) | Penyimpanan |
| `service` | InventoryService, ReportService, AuthService, ComponentFactory, SeedData, Input | Aturan bisnis dan laporan (Stream) |
| `prolog` | PrologBridge | Ekspor facts.pl lalu jalankan swipl |
| `ui` | LoginDialog, MainFrame, 4 panel tab | Tampilan Swing |

## Alur Java -> Prolog
1. Aksi di UI memanggil `PrologBridge`.
2. `InventoryService.exportFacts()` menulis ulang `prolog/facts.pl` dari data Java (stok, harga, relasi pengganti).
3. `swipl` memuat `prolog/rules.pl` (yang meng-consult facts.pl) dan menjalankan query.
4. Java membaca baris hasil berawalan `R:` dan menampilkannya.

Konvensi ID: Java `C006` = Prolog `c006` (huruf besar/kecil saja yang beda).
`prolog/facts.pl` dibuat otomatis, jangan diedit manual. Edit aturan hanya di `prolog/rules.pl`.

## Catatan
- Data masih disimpan di memori (hilang saat aplikasi ditutup). Penyimpanan file bisa ditambah di `Repository`/`InventoryService`.
- Password disimpan apa adanya untuk keperluan tugas.
