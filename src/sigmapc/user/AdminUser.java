package sigmapc.user;

import java.util.List;

/** Pengguna Admin Gudang dengan akses penuh termasuk harga beli dan laporan. */
public class AdminUser extends User {
    public AdminUser(String username, String password) {
        super(username, password, "admin");
    }

    @Override
    public boolean canEditBuyPrice() {
        return true;
    }

    @Override
    public List<String> getMenu() {
        return List.of(
                "1. Daftar Komponen",
                "2. Tambah Komponen",
                "3. Stok Masuk",
                "4. Stok Keluar",
                "5. Reservasi Stok",
                "6. Ubah Harga Beli / Jual",
                "7. Tambah Relasi Pengganti",
                "8. Cek Kompatibilitas & Rekomendasi (Prolog)",
                "9. Laporan Margin & Restock",
                "0. Logout");
    }
}
