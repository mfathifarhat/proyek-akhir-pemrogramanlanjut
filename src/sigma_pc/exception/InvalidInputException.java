package sigma_pc.exception;

/** Dilempar saat input tidak valid: teks pada kolom angka, harga/stok negatif, ID kosong, dll. */
public class InvalidInputException extends RuntimeException {
    public InvalidInputException(String message) {
        super(message);
    }
}
