package sigma_pc.exception;

/** Dilempar saat pengguna tidak punya hak akses (Business rule 3) atau login gagal. */
public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
