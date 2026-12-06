package sigmapc.model;

import java.util.List;
import sigmapc.exception.InvalidInputException;

/** Komponen RAM beserta tipe dan kecepatannya (MHz). */
public class RamComponent extends Component {
    private final String ramType;
    private final int speedMhz;

    public RamComponent(
            String id,
            String name,
            long buyPrice,
            long sellPrice,
            int qtyAvailable,
            int qtyReserved,
            int qtySold,
            int minStock,
            String ramType,
            int speedMhz) throws InvalidInputException {
        super(id, name, "RAM", buyPrice, sellPrice, qtyAvailable, qtyReserved, qtySold, minStock);
        validateText(ramType, "Tipe RAM");
        if (speedMhz <= 0) {
            throw new InvalidInputException("Kecepatan RAM harus lebih dari 0.");
        }
        this.ramType = ramType.trim();
        this.speedMhz = speedMhz;
    }

    public String getRamType() { return ramType; }
    public int getSpeedMhz() { return speedMhz; }

    @Override
    public String getSpecSummary() {
        return ramType + " " + speedMhz + "MHz";
    }

    @Override
    public List<String> toPrologFacts() {
        return List.of(String.format("ram('%s', '%s', '%s', %d).", getId(), getName(), ramType, speedMhz));
    }
}
