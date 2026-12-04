package sigma_pc.model;

import sigma_pc.exception.InsufficientStockException;
import sigma_pc.exception.InvalidInputException;

/**
 * Data dasar semua komponen gudang + aturan perubahan stok.
 * Field private; stok hanya boleh berubah lewat stockIn, sell, reserve, release, confirmSale (encapsulation).
 */
public abstract class Component implements PrologExportable {
    public static final String CPU = "CPU";
    public static final String MOTHERBOARD = "MOTHERBOARD";
    public static final String RAM = "RAM";
    public static final String PSU = "PSU";

    private final String id;
    private final String category;
    private String name;
    private long buyPrice;
    private long sellPrice;
    private int qtyAvailable;   // stok yang bebas dijual / direservasi
    private int qtyReserved;    // stok yang sedang "dipegang" pesanan
    private int qtySold;        // stok yang sudah terjual
    private int minStock;       // batas stok kritis

    protected Component(String id, String name, String category,
                        long buyPrice, long sellPrice, int qtyAvailable, int minStock) {
        this.id = normalizeId(id);
        this.category = category;
        setName(name);
        setBuyPrice(buyPrice);
        setSellPrice(sellPrice);
        if (qtyAvailable < 0) throw new InvalidInputException("Stok awal tidak boleh negatif");
        this.qtyAvailable = qtyAvailable;
        setMinStock(minStock);
    }

    /** ID Java huruf besar (C006). Di Prolog dipakai huruf kecil (c006). Hanya huruf/angka agar aman untuk Prolog. */
    public static String normalizeId(String raw) {
        if (raw == null || !raw.trim().matches("[A-Za-z0-9]{2,12}")) {
            throw new InvalidInputException("ID komponen harus 2-12 huruf/angka, tanpa spasi atau simbol");
        }
        return raw.trim().toUpperCase();
    }

    // ---------- operasi stok ----------
    public void stockIn(int qty) {
        requirePositive(qty);
        qtyAvailable += qty;
    }

    /** Stok keluar langsung (jual satuan tanpa reservasi). */
    public void sell(int qty) {
        requirePositive(qty);
        if (qty > qtyAvailable) throw new InsufficientStockException(id, qtyAvailable, qty);
        qtyAvailable -= qty;
        qtySold += qty;
    }

    /** TERSEDIA -> DIRESERVASI. */
    public void reserve(int qty) {
        requirePositive(qty);
        if (qty > qtyAvailable) throw new InsufficientStockException(id, qtyAvailable, qty);
        qtyAvailable -= qty;
        qtyReserved += qty;
    }

    /** DIRESERVASI -> TERSEDIA (reservasi dibatalkan). */
    public void release(int qty) {
        requirePositive(qty);
        if (qty > qtyReserved) throw new InvalidInputException("Stok direservasi " + id + " hanya " + qtyReserved);
        qtyReserved -= qty;
        qtyAvailable += qty;
    }

    /** DIRESERVASI -> TERJUAL (pesanan selesai). */
    public void confirmSale(int qty) {
        requirePositive(qty);
        if (qty > qtyReserved) throw new InvalidInputException("Stok direservasi " + id + " hanya " + qtyReserved);
        qtyReserved -= qty;
        qtySold += qty;
    }

    public long margin() {
        return sellPrice - buyPrice;
    }

    private static void requirePositive(int qty) {
        if (qty <= 0) throw new InvalidInputException("Jumlah harus lebih dari 0");
    }

    // ---------- diwajibkan diisi subclass ----------
    public abstract String getSpecSummary();

    @Override
    public abstract String toPrologFacts();

    /** Fakta yang sama untuk semua jenis komponen: stok dan harga jual. */
    protected String commonFacts() {
        return "stock('" + prologId() + "', " + qtyAvailable + ").\n"
             + "price('" + prologId() + "', " + sellPrice + ").\n";
    }

    /** Escape tanda kutip agar nama aman ditulis sebagai atom Prolog. */
    protected static String q(String text) {
        return text.replace("\\", "\\\\").replace("'", "\\'");
    }

    public String prologId() {
        return id.toLowerCase();
    }

    // ---------- getter / setter (setter memvalidasi) ----------
    public String getId() { return id; }
    public String getCategory() { return category; }
    public String getName() { return name; }
    public long getBuyPrice() { return buyPrice; }
    public long getSellPrice() { return sellPrice; }
    public int getQtyAvailable() { return qtyAvailable; }
    public int getQtyReserved() { return qtyReserved; }
    public int getQtySold() { return qtySold; }
    public int getMinStock() { return minStock; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) throw new InvalidInputException("Nama komponen tidak boleh kosong");
        this.name = name.trim();
    }
    public void setBuyPrice(long buyPrice) {
        if (buyPrice < 0) throw new InvalidInputException("Harga beli tidak boleh negatif");
        this.buyPrice = buyPrice;
    }
    public void setSellPrice(long sellPrice) {
        if (sellPrice < 0) throw new InvalidInputException("Harga jual tidak boleh negatif");
        this.sellPrice = sellPrice;
    }
    public void setMinStock(int minStock) {
        if (minStock < 0) throw new InvalidInputException("Stok minimum tidak boleh negatif");
        this.minStock = minStock;
    }

    @Override
    public String toString() {
        return id + " - " + name;
    }
}
