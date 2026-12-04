package sigma_pc.exception;

/** Dilempar saat stok keluar / reservasi melebihi stok tersedia (Business rule 1). */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String componentId, int available, int requested) {
        super("Stok " + componentId + " tersisa " + available + ", diminta " + requested);
    }
}
