package sigmapc.model;

import java.util.List;
import sigmapc.exception.InvalidInputException;

/** Komponen Motherboard beserta spesifikasi socket dan tipe RAM. */
public class MotherboardComponent extends Component {
    private final String socket;
    private final String ramType;

    public MotherboardComponent(
            String id,
            String name,
            long buyPrice,
            long sellPrice,
            int qtyAvailable,
            int qtyReserved,
            int qtySold,
            int minStock,
            String socket,
            String ramType) throws InvalidInputException {
        super(id, name, "Motherboard", buyPrice, sellPrice, qtyAvailable, qtyReserved, qtySold, minStock);
        validateText(socket, "Socket Motherboard");
        validateText(ramType, "Tipe RAM Motherboard");
        this.socket = socket.trim();
        this.ramType = ramType.trim();
    }

    public String getSocket() {
        return socket;
    }

    public String getRamType() {
        return ramType;
    }

    @Override
    public String getSpecSummary() {
        return "Socket " + socket + ", RAM " + ramType;
    }

    @Override
    public List<String> toPrologFacts() {
        return List.of(String.format("motherboard('%s', '%s', '%s', '%s').", getId(), getName(), socket, ramType));
    }
}
