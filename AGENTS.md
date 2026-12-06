# AGENTS.md — SIGMA-PC

Panduan untuk agen AI (dan kontributor) yang bekerja di proyek ini. Baca seluruhnya sebelum mengubah kode.

## 1. Ringkasan Proyek

**SIGMA-PC: Sistem Inventaris Gudang & Manajemen Assembly PC** adalah Tugas Besar mata kuliah Pemrograman Lanjut (S1 Teknik Informatika, offering B, Kelompok 1). Proyek ini menggabungkan dua modul yang membahas domain yang sama:

- **Java (JDK 17+)**: aplikasi **terminal/CLI** untuk stok, harga, reservasi, validasi input, laporan, dan hak akses per peran.
- **Prolog (SWI-Prolog)**: knowledge base untuk kompatibilitas rakitan (CPU, motherboard, RAM, PSU), pencarian rakitan dalam budget (backtracking), dan penelusuran pengganti komponen (rekursi).

Java dan Prolog **tidak wajib terintegrasi langsung**. Keduanya boleh berjalan sebagai dua modul terpisah, asalkan ID, domain, dan aturan datanya konsisten. Java menyimpan datanya di `data.pl`, lalu mengekspor subset fakta untuk penalaran ke `facts.pl`, dan Prolog dijalankan terhadap `facts.pl` itu.

Pengguna: **Admin Gudang** (stok, harga beli/jual, restock) dan **Sales/Teknisi Rakit** (cek kompatibilitas, rekomendasi rakitan, reservasi stok).

## 2. Keputusan Teknis yang Sudah Final

| Aspek | Keputusan |
| :-- | :-- |
| Antarmuka | **Terminal saja, tanpa GUI.** Dokumen desain menyebut dialog login dan tab. Di sini itu diterjemahkan menjadi menu teks berulang (login → menu sesuai peran). |
| Build | **Tanpa build tool.** Kompilasi dengan `javac`, jalankan dengan `java`. Jangan menambah `pom.xml`, `build.gradle`, atau dependensi eksternal. |
| Java | JDK 17+, hanya library standar. |
| Prolog | SWI-Prolog. |
| Persistensi | `prolog/data.pl` adalah penyimpanan lengkap yang dibaca dan ditulis Java. Saat aplikasi berjalan, data dimuat ke `Repository` (Map) di memori. Jangan menambah database. |
| Bahasa | Dokumentasi, pesan ke pengguna, dan komentar: **Bahasa Indonesia**. Nama class, method, dan predikat: Inggris sesuai desain. |

## 3. Ruang Lingkup (Jangan Dilanggar)

Yang **tidak** dibuat:

1. Pembayaran online.
2. Kompatibilitas selain CPU, motherboard, RAM, PSU. GPU, storage, casing, dan cooler **tidak** dimodelkan di Prolog.
3. Manajemen pelanggan, supplier, pajak, atau harga real-time marketplace.

Jangan menambah class, rule, atau fitur tanpa fungsi yang jelas. Rubrik menilai alasan keberadaan tiap class dan rule. Jumlah minimum bukan alasan untuk menambah kode.

## 4. Struktur Direktori (Usulan)

```
sigma-pc/
├── AGENTS.md
├── README.md
├── src/
│   └── sigmapc/
│       ├── Main.java
│       ├── model/        # Component, Cpu/Motherboard/Ram/PsuComponent, AssemblyOrder
│       ├── user/         # User, AdminUser, SalesUser
│       ├── repo/         # Repository<T>
│       ├── service/      # InventoryService, ReportService, PrologBridge, DataStore
│       ├── exception/    # InsufficientStock, InvalidInput, AccessDenied
│       └── cli/          # menu terminal, pembacaan input
├── prolog/
│   ├── knowledge_base.pl # rule statis (R1–R3, substitute), diedit manual
│   ├── data.pl           # penyimpanan lengkap, dibaca dan ditulis Java
│   └── facts.pl          # ekspor untuk Prolog, DIHASILKAN Java dari data.pl
├── test/                 # pengujian Java
├── docs/                 # UML, hasil uji, log AI
└── out/                  # hasil kompilasi (jangan di-commit)
```

Jika struktur berbeda sudah ada di repo, ikuti yang ada dan jangan memindahkan file tanpa alasan.

## 5. Perintah

```bash
# Kompilasi (dari root proyek)
mkdir -p out
javac -d out $(find src -name "*.java")

# Jalankan aplikasi
java -cp out sigmapc.Main

# Kompilasi + jalankan pengujian (sesuaikan dengan cara uji yang dipilih, lihat §9)
javac -d out $(find src test -name "*.java")
java -cp out sigmapc.TestRunner

# Prolog interaktif
swipl -s prolog/knowledge_base.pl -s prolog/facts.pl

# Prolog sekali jalan (contoh Q1)
swipl -q -s prolog/knowledge_base.pl -s prolog/facts.pl \
  -g "valid_build('c006','c101','c201','c302') -> writeln(true) ; writeln(false)" -t halt
```

## 6. Arsitektur Java

### 6.1 Class dan tanggung jawab

| Class / interface | Tanggung jawab |
| :-- | :-- |
| `Component` (abstract) | Data dasar dan stok: `id, name, category, buyPrice, sellPrice, qtyAvailable, qtyReserved, qtySold, minStock`. Method: `getSpecSummary()` (abstract), `margin()`, `reserve(qty)`, `sell(qty)`, `stockIn(qty)`. |
| `CpuComponent`, `MotherboardComponent`, `RamComponent`, `PsuComponent` | Spesifikasi per jenis. Override `getSpecSummary()` dan `toPrologFacts()`. |
| `PrologExportable` (interface) | Kontrak `toPrologFacts()`. |
| `User` (abstract), `AdminUser`, `SalesUser` | Login dan hak akses: `canEditBuyPrice()`, `getMenu()` (dioverride). |
| `Repository<T>` | Penyimpanan generik berbasis `Map<String,T>`: `add`, `findById`, `getAll`, `remove`. |
| `InventoryService` | `addComponent`, `stockIn`, `stockOut`, `reserve`, `exportFacts`, serta relasi pengganti. |
| `AssemblyOrder` | `id, customer, daftar komponen, biaya jasa rakit`; `totalSell()`, `totalBuy()`, `margin()`. |
| `DataStore` (usulan) | Membaca dan menulis `prolog/data.pl` (memuat ke `Repository` saat start, menyimpan setelah tiap perubahan). Lihat §8. |
| `ReportService` | Laporan dengan Stream: `sortByMargin()`, `lowStock()`, `restockCost()`. |
| `InsufficientStockException`, `InvalidInputException`, `AccessDeniedException` | Kesalahan domain dengan pesan spesifik. |

### 6.2 Penerapan OOP yang harus tetap terlihat

- **Encapsulation**: field `Component` private. Setter menolak harga negatif. Jumlah stok hanya berubah lewat `reserve`, `sell`, `stockIn`.
- **Inheritance + overriding**: `Component` → 4 subclass, `User` → `AdminUser`/`SalesUser`.
- **Polymorphism**: satu loop atas `List<Component>` memanggil `getSpecSummary()`. Menu mengikuti tipe `User`.
- **Abstract class**: `Component`, `User`. **Interface**: `PrologExportable`.
- **Collections/Generics**: `Repository<T>`, `Map<String,User>` untuk login (key = username), `List<Component>` untuk hasil filter.
- **Stream/Lambda (minimal 2)**:
  - Laporan margin: `sorted(Comparator.comparingLong(Component::margin).reversed())`.
  - Estimasi restock: `filter(c -> c.getQtyAvailable() <= c.getMinStock())` → `mapToLong(...)` → `sum()`. Gunakan `long` untuk rupiah.

### 6.3 Fitur Java yang harus berfungsi

| ID | Fitur | Perilaku yang diuji |
| :-- | :-- | :-- |
| J1 | CRUD komponen | Harga atau stok negatif ditolak (`InvalidInputException`). |
| J2 | Stok masuk/keluar dan reservasi | Melebihi stok tersedia ditolak (`InsufficientStockException`, contoh pesan "Stok C101 tersisa 1, diminta 2"), stok tidak berubah. Stok yang direservasi tidak bisa dijual atau direservasi ke pesanan lain. |
| J3 | Login dan menu per peran | Sales tidak bisa mengubah harga beli (`AccessDeniedException`). |
| J4 | Laporan stok dan margin | Urut margin tertinggi. Filter stok di bawah batas minimum beserta estimasi biaya restock. |

### 6.4 Aturan bisnis dan kualitas (wajib dipertahankan)

1. Stok keluar atau reservasi tidak boleh melebihi stok tersedia.
2. Stok berstatus `DIRESERVASI` tidak boleh dijual atau direservasi ke pesanan lain.
3. Hanya Admin yang boleh mengubah harga beli.
4. **Input tidak valid** (teks pada kolom angka, nilai negatif) tidak boleh menghentikan aplikasi. Tampilkan peringatan, lalu kembali ke menu. Tangkap `NumberFormatException` dan ubah menjadi `InvalidInputException`.
5. Penelusuran pengganti tidak boleh berputar tanpa henti. Penolakan kompatibilitas harus menyebut alasannya.

## 7. Arsitektur Prolog

### 7.1 Fakta (minimal 10, dihasilkan Java ke `facts.pl`)

`cpu/4`, `cpu_supported_ram/2`, `motherboard/4`, `ram/4`, `psu/3`, `stock/2`, `price/2`, `direct_substitute/2`, `assembly_fee/1`.

Contoh:

```prolog
cpu('c001', 'Intel Core i5-12400', 'LGA1700', 65).
cpu_supported_ram('c001', 'DDR4').
motherboard('m001', 'MSI B660M', 'LGA1700', 'DDR4').
ram('r001', 'Corsair Vengeance 8GB', 'DDR4', 3200).
psu('p001', 'Corsair CV550', 550).
stock('c001', 10).
price('c001', 2500000).
direct_substitute('c004', 'c006').
assembly_fee(250000).
```

### 7.2 Rule

| Rule | Syarat |
| :-- | :-- |
| `valid_build/4` (R1) | Socket CPU = socket mobo; tipe RAM mobo didukung CPU; tipe RAM dipilih = tipe RAM mobo; daya PSU ≥ TDP CPU + 150 W cadangan. |
| `build_issue/5` (R2) | Menghasilkan alasan penolakan: socket beda, tipe RAM tidak cocok, atau daya PSU kurang. |
| `affordable_build/5` (R3) | `valid_build/4` terpenuhi, semua komponen `stock > 0`, total harga ≤ budget. Multi-solusi lewat backtracking. |
| `substitute/2,3` (rekursif) | Base case: `direct_substitute` ke komponen yang `stock > 0`. Recursive case: telusuri pengganti dari pengganti. Parameter `Visited` mencegah siklus (`\+ member(...)`). |

### 7.3 Query uji yang direncanakan

| No | Query | Hasil |
| :-- | :-- | :-- |
| Q1 | `valid_build('c006','c101','c201','c302').` | `true` |
| Q2 | `valid_build('c004','c101','c201','c302').` | `false` (kasus gagal) |
| Q3 | `build_issue('c004','c101','c201','c302',Alasan).` | `Alasan = 'Socket CPU dan motherboard tidak cocok'` |
| Q4 | `affordable_build(7000000,Cpu,Mobo,Ram,Psu).` | Beberapa solusi (multi-solusi) |
| Q5 | `substitute('c004',Pengganti).` | `c006 ; c008 ; false` (rekursif) |

## 8. Kontrak Data Java ↔ Prolog

ID adalah kunci penghubung. **ID komponen di Java harus identik dengan atom di Prolog** (contoh `"c006"` ↔ `'c006'`). Jangan mengubah kapitalisasi atau format ID di satu sisi saja.

### 8.1 Dua file data, dua peran

| File | Fungsi | Siapa menulis | Siapa membaca |
| :-- | :-- | :-- | :-- |
| `prolog/data.pl` | **Penyimpanan lengkap** (sumber kebenaran data) | Java (`DataStore`) | Java |
| `prolog/facts.pl` | **Ekspor untuk Prolog**: hanya fakta yang dibutuhkan rule | Java (`exportFacts`, dari data di memori) | SWI-Prolog |

Alasan dipisah: harga beli, reservasi, `minStock`, dan akun pengguna tidak dibutuhkan rule Prolog, dan harga beli hanya boleh diketahui Admin. Data sensitif tidak boleh masuk `facts.pl`.

### 8.2 Isi `data.pl` (penyimpanan lengkap)

Satu fakta per baris, atom selalu dikutip tunggal, angka tanpa kutip, setiap fakta diakhiri titik.

| Predikat | Isi |
| :-- | :-- |
| `cpu/4`, `motherboard/4`, `ram/4`, `psu/3` | Spesifikasi (sama dengan di `facts.pl`) |
| `cpu_supported_ram/2` | Tipe RAM yang didukung CPU |
| `buy_price/2`, `sell_price/2` | `(Id, Harga)` dalam rupiah |
| `qty/4` | `(Id, Tersedia, Direservasi, Terjual)` |
| `min_stock/2` | `(Id, Batas)` |
| `reservation/4` | `(IdReservasi, IdKomponen, Jumlah, Pelanggan)` |
| `direct_substitute/2` | Relasi pengganti langsung |
| `assembly_fee/1` | Biaya jasa rakit |
| `user/3` | `(Username, Password, Role)`. Password teks biasa hanya untuk keperluan tugas kuliah, jangan dipakai di sistem nyata |

Predikat di atas, selain spesifikasi, adalah **usulan**. Sesuaikan jika tim mengubah model data, tetapi tetap pertahankan satu fakta per baris.

### 8.3 Isi `facts.pl` (ekspor, jangan diedit manual)

Diturunkan dari data di memori setiap kali diekspor:

| Data | Sumber di Java | Predikat di `facts.pl` | Kapan diekspor |
| :-- | :-- | :-- | :-- |
| Spesifikasi | Subclass `Component` + `toPrologFacts()` | `cpu/4`, `motherboard/4`, `ram/4`, `psu/3`, `cpu_supported_ram/2` | Sebelum Prolog dijalankan |
| Harga jual | `sellPrice` | `price/2` | Sebelum sesi rekomendasi |
| Stok | `qtyAvailable` | `stock/2` (stok 0 tetap ditulis `stock(Id, 0)`) | Sebelum sesi rekomendasi |
| Pengganti | Relasi di `InventoryService` | `direct_substitute/2` | Sebelum sesi rekomendasi |
| Biaya rakit | konstanta | `assembly_fee/1` | Sebelum sesi rekomendasi |

**Tidak boleh** ada di `facts.pl`: `buy_price`, `qty` lengkap, `reservation`, `min_stock`, `user`.

### 8.4 Alur baca dan tulis

1. **Start aplikasi**: `DataStore` membaca `data.pl` → mengisi `Repository` di memori. Jika file belum ada, mulai dengan data kosong atau data awal (seed), jangan crash.
2. **Setiap perubahan** (stok masuk/keluar, reservasi, ubah harga, ubah relasi pengganti): validasi → ubah objek di memori → tulis ulang `data.pl`.
3. **Menu rekomendasi/kompatibilitas**: validasi input (budget positif) → ekspor `facts.pl` dari data di memori → jalankan SWI-Prolog → parse hasil → tampilkan tabel di terminal.

### 8.5 Aturan parsing dan penulisan `data.pl`

- Parsing hanya dengan `java.util.regex` dan `java.nio.file` (tanpa library tambahan). Pola per predikat, contoh: `^cpu\('([^']*)',\s*'([^']*)',\s*'([^']*)',\s*(\d+)\)\.$`.
- Nama atau teks yang mengandung tanda kutip tunggal `'` **ditolak** saat input (`InvalidInputException`) supaya tidak merusak format.
- Baris kosong dan baris komentar `%` diabaikan. Baris yang tidak cocok pola mana pun: tampilkan peringatan (nomor baris), lewati, dan lanjutkan memuat.
- Tulis ke file sementara (`data.pl.tmp`) lalu ganti nama ke `data.pl` agar file tidak setengah tertulis jika proses terhenti.
- Hasil baca harus lolos validasi yang sama dengan input pengguna (tidak ada harga/stok negatif). Data yang melanggar dilaporkan, bukan dimuat diam-diam.

### 8.6 Memanggil SWI-Prolog dari Java

Gunakan `ProcessBuilder` ke `swipl` **tanpa library tambahan**, dengan `-g` untuk query dan `-t halt` agar proses selesai. Beri batas waktu pada `waitFor`. Jika `swipl` tidak ditemukan di PATH, tampilkan pesan jelas dan jangan crash. Hanya `facts.pl` dan `knowledge_base.pl` yang dimuat ke Prolog, bukan `data.pl`.

## 9. Pengujian

Tanpa build tool, jadi tidak ada JUnit otomatis kecuali tim memutuskan menaruh JAR-nya secara eksplisit. Sampai ada keputusan, gunakan test runner sederhana berbasis `main` dan `assert`/pencetakan PASS/FAIL.

Minimum: **5 pengujian Java** dan **5 query Prolog**, mencakup kasus positif, negatif, dan batas.

Pengujian Java yang disarankan:

1. Reservasi melebihi stok → `InsufficientStockException`, stok tidak berubah.
2. Reservasi sah → stok tersedia turun, ID reservasi dibuat.
3. Setelah stok habis, reservasi pelanggan kedua ditolak.
4. Harga/stok negatif → `InvalidInputException`.
5. Sales mengubah harga beli → `AccessDeniedException`.
6. Simpan lalu muat ulang `data.pl`: seluruh komponen, stok, dan reservasi identik dengan sebelum disimpan.
7. Baris `data.pl` yang rusak dilaporkan dan dilewati tanpa membuat aplikasi berhenti.
8. `facts.pl` hasil ekspor tidak memuat `buy_price`, `reservation`, atau `user`.
9. Laporan margin terurut menurun dan `restockCost()` benar (nilai batas: stok tepat sama dengan `minStock` ikut dihitung).

Jalankan semua pengujian sebelum menyatakan pekerjaan selesai.

## 10. Konvensi Kode

- Penamaan Java standar: `PascalCase` class, `camelCase` method/field, `UPPER_SNAKE_CASE` konstanta.
- Predikat Prolog `snake_case`, atom ID diapit kutip tunggal.
- Pesan error ke pengguna dalam Bahasa Indonesia, spesifik (sebut nilai tersedia vs diminta).
- Uang disimpan sebagai `long` (rupiah), bukan `double`.
- Jangan menelan exception diam-diam. Tangkap di lapisan CLI, tampilkan pesan, lalu lanjutkan loop menu.
- Komentar menjelaskan alasan, bukan mengulang kode.
- Perubahan kecil dan terfokus. Jangan refactor besar tanpa diminta.

## 11. Aturan untuk Agen AI

- Baca file yang relevan sebelum mengedit. Jangan menebak nama class/method yang belum ada.
- Jangan mengedit `prolog/facts.pl` manual. File itu dihasilkan Java.
- `prolog/data.pl` hanya ditulis lewat `DataStore`. Jangan memuat `data.pl` ke Prolog dan jangan memasukkan harga beli, reservasi, atau akun pengguna ke `facts.pl`.
- Jangan melanggar ruang lingkup (§3) atau menambah dependensi.
- Setelah mengubah kode, kompilasi dan jalankan pengujian, lalu laporkan hasilnya apa adanya.
- Jika desain ambigu atau bertentangan, **tanyakan dulu**. Jangan memutuskan sendiri.
- **Integritas AIAS**: penggunaan AI harus dicatat. Tambahkan entri ke `docs/AI_LOG.md` (tanggal, tujuan, ringkasan prompt, bagian yang dipakai, cara verifikasi). Semua keluaran AI wajib ditinjau dan dipahami anggota kelompok.

## 12. Dokumen yang Harus Ada saat Serah Terima

`README.md` (cara menjalankan), UML, hasil uji (Java dan Prolog), log AI, serta petunjuk menjalankan untuk kelompok lain (Minggu 14: tukar proyek, code review, refactoring, fitur baru). Tulis kode agar mudah dibaca dan dimodifikasi pihak lain.

## 13. Hal yang Belum Konsisten di Dokumen Desain (Perlu Diputuskan Tim)

- **Format ID**: contoh fakta memakai `c001` (CPU) dan `m001` (motherboard), tetapi query memakai `c006` (CPU) dan `c101` (motherboard), `c201` (RAM), `c302` (PSU). Tetapkan satu skema ID dan samakan di Java, Prolog, dan dokumen.
- **`price/2`**: tabel desain mendeskripsikannya sama dengan `stock/2`. Maknanya yang benar adalah harga jual.
- **Peran**: dokumen memakai "Sales" dan "Teknisi" bergantian. Putuskan satu istilah (`SalesUser`).
- **Pengujian**: belum ditentukan apakah memakai JUnit manual atau test runner sendiri (lihat §9).
- **Pemanggilan Prolog dari Java**: dokumen hanya menyebut ekspor file `.pl`. AGENTS.md ini mengusulkan `ProcessBuilder` (§8.6). Konfirmasi dengan tim.
- **Predikat `data.pl`**: `buy_price/2`, `sell_price/2`, `qty/4`, `min_stock/2`, `reservation/4`, `user/3` adalah usulan tambahan di luar dokumen desain (§8.2). Konfirmasi dengan tim sebelum implementasi.
- **Penyimpanan di dokumen desain**: desain menyebut penyimpanan sementara/in-memory. Penyimpanan permanen lewat `data.pl` adalah tambahan. Pastikan sesuai ekspektasi dosen.
