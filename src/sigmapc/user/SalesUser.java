package sigmapc.user;

import java.util.List;

/** Pengguna Sales/Teknisi Rakit tanpa akses mengubah harga beli dan laporan margin. */
public class SalesUser extends User {
    public SalesUser(String username, String password) {
        super(username, password, "sales");
    }

    @Override
    public boolean canEditBuyPrice() {
        return false;
    }

    @Override
    public List<String> getMenu() {
        return List.of(
                "1. Daftar Komponen",
                "2. Reservasi Stok",
                "3. Cek Kompatibilitas & Rekomendasi (Prolog)",
                "0. Logout");
    }
}
