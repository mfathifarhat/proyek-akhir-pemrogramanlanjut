package sigmapc.exception;

/** Kesalahan saat peran pengguna tidak berhak melakukan aksi tertentu. */
public class AccessDeniedException extends Exception {
    public AccessDeniedException(String message) {
        super(message);
    }
}
