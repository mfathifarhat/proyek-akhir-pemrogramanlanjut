package sigmapc.exception;

/** Kesalahan saat stok tersedia tidak mencukupi untuk keluar atau reservasi. */
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String message) {
        super(message);
    }
}
