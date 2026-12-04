package sigma_pc.model;

import java.util.List;

/** Pengguna sistem. Hak akses dan menu ditentukan subclass (polymorphism). */
public abstract class User {
    public static final String TAB_INVENTORY = "Inventaris";
    public static final String TAB_ASSEMBLY = "Rakit & Rekomendasi";
    public static final String TAB_RESERVATION = "Reservasi";
    public static final String TAB_REPORT = "Laporan";

    private final String username;
    private final String password;
    private final String displayName;

    protected User(String username, String password, String displayName) {
        this.username = username;
        this.password = password;
        this.displayName = displayName;
    }

    public boolean checkPassword(String input) {
        return password.equals(input);
    }

    /** Hanya Admin yang boleh mengubah harga beli (Business rule 3). */
    public abstract boolean canEditBuyPrice();

    /** Daftar tab yang tampil untuk peran ini. */
    public abstract List<String> getMenu();

    public abstract String getRole();

    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
}
