package sigmapc.model;

import sigmapc.exception.InsufficientStockException;
import sigmapc.exception.InvalidInputException;

/** Kelas dasar abstrak untuk semua komponen inventaris PC. */
public abstract class Component implements PrologExportable {
    private final String id;
    private final String name;
    private final String category;
    private long buyPrice;
    private long sellPrice;
    private int qtyAvailable;
    private int qtyReserved;
    private int qtySold;
    private int minStock;

    protected Component(
            String id,
            String name,
            String category,
            long buyPrice,
            long sellPrice,
            int qtyAvailable,
            int qtyReserved,
            int qtySold,
            int minStock) throws InvalidInputException {
        validateText(id, "ID komponen");
        validateText(name, "Nama komponen");
        validateText(category, "Kategori");
        validateNonNegative(buyPrice, "Harga beli");
        validateNonNegative(sellPrice, "Harga jual");
        validateNonNegative(qtyAvailable, "Stok tersedia");
        validateNonNegative(qtyReserved, "Stok direservasi");
        validateNonNegative(qtySold, "Stok terjual");
        validateNonNegative(minStock, "Batas stok minimum");

        this.id = id.trim();
        this.name = name.trim();
        this.category = category.trim();
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.qtyAvailable = qtyAvailable;
        this.qtyReserved = qtyReserved;
        this.qtySold = qtySold;
        this.minStock = minStock;
    }

    /** Validasi teks agar tidak kosong dan tidak mengandung kutip tunggal (merusak format .pl). */
    public static void validateText(String value, String fieldName) throws InvalidInputException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " tidak boleh kosong.");
        }
        if (value.contains("'")) {
            throw new InvalidInputException(fieldName + " tidak boleh mengandung tanda kutip tunggal (').");
        }
    }

    public static void validateNonNegative(long value, String fieldName) throws InvalidInputException {
        if (value < 0) {
            throw new InvalidInputException(fieldName + " tidak boleh bernilai negatif (" + value + ").");
        }
    }

    // Getter dan setter
    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public long getBuyPrice() { return buyPrice; }
    public long getSellPrice() { return sellPrice; }
    public int getQtyAvailable() { return qtyAvailable; }
    public int getQtyReserved() { return qtyReserved; }
    public int getQtySold() { return qtySold; }
    public int getMinStock() { return minStock; }

    public void setBuyPrice(long buyPrice) throws InvalidInputException {
        validateNonNegative(buyPrice, "Harga beli");
        this.buyPrice = buyPrice;
    }

    public void setSellPrice(long sellPrice) throws InvalidInputException {
        validateNonNegative(sellPrice, "Harga jual");
        this.sellPrice = sellPrice;
    }

    public long margin() {
        return sellPrice - buyPrice;
    }

    public void stockIn(int qty) throws InvalidInputException {
        if (qty <= 0) {
            throw new InvalidInputException("Jumlah stok masuk harus lebih dari 0.");
        }
        qtyAvailable += qty;
    }

    public void sell(int qty) throws InvalidInputException, InsufficientStockException {
        if (qty <= 0) {
            throw new InvalidInputException("Jumlah stok keluar harus lebih dari 0.");
        }
        if (qty > qtyAvailable) {
            throw new InsufficientStockException(
                    "Stok " + id + " tersisa " + qtyAvailable + ", diminta " + qty);
        }
        qtyAvailable -= qty;
        qtySold += qty;
    }

    public void reserve(int qty) throws InvalidInputException, InsufficientStockException {
        if (qty <= 0) {
            throw new InvalidInputException("Jumlah reservasi harus lebih dari 0.");
        }
        if (qty > qtyAvailable) {
            throw new InsufficientStockException(
                    "Stok " + id + " tersisa " + qtyAvailable + ", diminta " + qty);
        }
        qtyAvailable -= qty;
        qtyReserved += qty;
    }

    public abstract String getSpecSummary();
}
