package sigmapc.model;

import java.util.List;

/** Kontrak ekspor fakta komponen ke format Prolog. */
public interface PrologExportable {
    List<String> toPrologFacts();
}
