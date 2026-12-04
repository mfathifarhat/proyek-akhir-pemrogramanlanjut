package sigma_pc.model;

/** Kontrak: setiap objek yang boleh diekspor ke Prolog harus bisa menulis faktanya sendiri. */
public interface PrologExportable {
    /** @return satu atau beberapa fakta Prolog (satu fakta per baris, diakhiri titik). */
    String toPrologFacts();
}
