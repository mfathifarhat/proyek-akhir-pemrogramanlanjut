package sigma_pc.service;

import sigma_pc.exception.InvalidInputException;

/** Helper pengubah teks menjadi angka. Teks seperti "abc" menjadi InvalidInputException, bukan crash. */
public final class Input {
    private Input() {}

    public static long parseLong(String text, String label) {
        try {
            return Long.parseLong(text.trim().replace(".", ""));
        } catch (RuntimeException e) {
            throw new InvalidInputException(label + " harus berupa angka bulat");
        }
    }

    public static int parseInt(String text, String label) {
        long value = parseLong(text, label);
        if (value > Integer.MAX_VALUE || value < Integer.MIN_VALUE) {
            throw new InvalidInputException(label + " terlalu besar");
        }
        return (int) value;
    }
}
