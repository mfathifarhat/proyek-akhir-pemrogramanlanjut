package sigmapc.model;

import java.util.ArrayList;
import java.util.List;
import sigmapc.exception.InvalidInputException;

/** Komponen CPU beserta spesifikasi socket, TDP, dan tipe RAM yang didukung. */
public class CpuComponent extends Component {
    private final String socket;
    private final int tdp;
    private final List<String> supportedRamTypes;

    public CpuComponent(
            String id,
            String name,
            long buyPrice,
            long sellPrice,
            int qtyAvailable,
            int qtyReserved,
            int qtySold,
            int minStock,
            String socket,
            int tdp,
            List<String> supportedRamTypes) throws InvalidInputException {
        super(id, name, "CPU", buyPrice, sellPrice, qtyAvailable, qtyReserved, qtySold, minStock);
        validateText(socket, "Socket CPU");
        if (tdp <= 0) {
            throw new InvalidInputException("TDP CPU harus lebih dari 0.");
        }
        if (supportedRamTypes == null || supportedRamTypes.isEmpty()) {
            throw new InvalidInputException("CPU minimal mendukung satu tipe RAM.");
        }
        for (String ram : supportedRamTypes) {
            validateText(ram, "Tipe RAM didukung");
        }
        this.socket = socket.trim();
        this.tdp = tdp;
        this.supportedRamTypes = List.copyOf(supportedRamTypes);
    }

    public String getSocket() { return socket; }
    public int getTdp() { return tdp; }
    public List<String> getSupportedRamTypes() { return supportedRamTypes; }

    @Override
    public String getSpecSummary() {
        return "Socket " + socket + ", TDP " + tdp + "W, RAM " + String.join("/", supportedRamTypes);
    }

    @Override
    public List<String> toPrologFacts() {
        List<String> facts = new ArrayList<>();
        facts.add(String.format("cpu('%s', '%s', '%s', %d).", getId(), getName(), socket, tdp));
        for (String ramType : supportedRamTypes) {
            facts.add(String.format("cpu_supported_ram('%s', '%s').", getId(), ramType));
        }
        return facts;
    }
}
