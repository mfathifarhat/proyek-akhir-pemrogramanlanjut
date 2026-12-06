package sigmapc.exception;

/** Kesalahan saat input pengguna tidak valid atau melanggar format data. */
public class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}
