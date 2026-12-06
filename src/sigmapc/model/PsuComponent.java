package sigmapc.model;

import java.util.List;
import sigmapc.exception.InvalidInputException;

/** Komponen PSU beserta daya dalam Watt. */
public class PsuComponent extends Component {
    private final int watt;

    public PsuComponent(
            String id,
            String name,
            long buyPrice,
            long sellPrice,
            int qtyAvailable,
            int qtyReserved,
            int qtySold,
            int minStock,
            int watt) throws InvalidInputException {
        super(id, name, "PSU", buyPrice, sellPrice, qtyAvailable, qtyReserved, qtySold, minStock);
        if (watt <= 0) {
            throw new InvalidInputException("Daya PSU harus lebih dari 0.");
        }
        this.watt = watt;
    }

    public int getWatt() { return watt; }

    @Override
    public String getSpecSummary() {
        return watt + "W";
    }

    @Override
    public List<String> toPrologFacts() {
        return List.of(String.format("psu('%s', '%s', %d).", getId(), getName(), watt));
    }
}
