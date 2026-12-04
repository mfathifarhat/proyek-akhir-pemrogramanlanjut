package sigma_pc.model;

import sigma_pc.exception.InvalidInputException;

public class RamComponent extends Component {
    private final String ramType;
    private final int capacityGb;
    private final int speedMhz;

    public RamComponent(String id, String name, long buyPrice, long sellPrice, int qty, int minStock,
                        String ramType, int capacityGb, int speedMhz) {
        super(id, name, RAM, buyPrice, sellPrice, qty, minStock);
        if (ramType == null || ramType.trim().isEmpty()) throw new InvalidInputException("Tipe RAM tidak boleh kosong");
        if (capacityGb <= 0 || speedMhz <= 0) throw new InvalidInputException("Kapasitas dan kecepatan RAM harus lebih dari 0");
        this.ramType = ramType.trim();
        this.capacityGb = capacityGb;
        this.speedMhz = speedMhz;
    }

    @Override
    public String getSpecSummary() {
        return ramType + ", " + capacityGb + "GB, " + speedMhz + "MHz";
    }

    @Override
    public String toPrologFacts() {
        return "ram('" + prologId() + "', '" + q(getName()) + "', '" + q(ramType) + "', " + speedMhz + ").\n"
             + commonFacts();
    }
}
