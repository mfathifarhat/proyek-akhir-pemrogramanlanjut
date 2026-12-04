package sigma_pc.exception;

/** Dilempar saat SWI-Prolog tidak ditemukan atau query Prolog gagal dijalankan. */
public class PrologException extends RuntimeException {
    public PrologException(String message) {
        super(message);
    }
}
