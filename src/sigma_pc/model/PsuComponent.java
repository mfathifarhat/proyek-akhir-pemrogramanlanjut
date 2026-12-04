package sigma_pc.model;

import sigma_pc.exception.InvalidInputException;

public class PsuComponent extends Component {
    private final int watt;

    public PsuComponent(String id, String name, long buyPrice, long sellPrice, int qty, int minStock, int watt) {
        super(id, name, PSU, buyPrice, sellPrice, qty, minStock);
        if (watt <= 0) throw new InvalidInputException("Daya PSU harus lebih dari 0");
        this.watt = watt;
    }

    @Override
    public String getSpecSummary() {
        return watt + " Watt";
    }

    @Override
    public String toPrologFacts() {
        return "psu('" + prologId() + "', '" + q(getName()) + "', " + watt + ").\n" + commonFacts();
    }
}
