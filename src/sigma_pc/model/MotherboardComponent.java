package sigma_pc.model;

import sigma_pc.exception.InvalidInputException;

public class MotherboardComponent extends Component {
    private final String socket;
    private final String ramType;

    public MotherboardComponent(String id, String name, long buyPrice, long sellPrice, int qty, int minStock,
                                String socket, String ramType) {
        super(id, name, MOTHERBOARD, buyPrice, sellPrice, qty, minStock);
        if (socket == null || socket.trim().isEmpty()) throw new InvalidInputException("Socket motherboard tidak boleh kosong");
        if (ramType == null || ramType.trim().isEmpty()) throw new InvalidInputException("Tipe RAM motherboard tidak boleh kosong");
        this.socket = socket.trim();
        this.ramType = ramType.trim();
    }

    @Override
    public String getSpecSummary() {
        return "Socket " + socket + ", slot " + ramType;
    }

    @Override
    public String toPrologFacts() {
        return "motherboard('" + prologId() + "', '" + q(getName()) + "', '" + q(socket) + "', '" + q(ramType) + "').\n"
             + commonFacts();
    }
}
