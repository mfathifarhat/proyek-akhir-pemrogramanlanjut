package sigma_pc.model;

import java.util.ArrayList;
import java.util.List;
import sigma_pc.exception.InvalidInputException;

public class CpuComponent extends Component {
    private final String socket;
    private final int tdp;
    private final List<String> supportedRam;   // contoh: DDR4, DDR5

    public CpuComponent(String id, String name, long buyPrice, long sellPrice, int qty, int minStock,
                        String socket, int tdp, List<String> supportedRam) {
        super(id, name, CPU, buyPrice, sellPrice, qty, minStock);
        if (socket == null || socket.trim().isEmpty()) throw new InvalidInputException("Socket CPU tidak boleh kosong");
        if (tdp <= 0) throw new InvalidInputException("TDP harus lebih dari 0");
        if (supportedRam == null || supportedRam.isEmpty()) throw new InvalidInputException("Tipe RAM yang didukung CPU wajib diisi");
        this.socket = socket.trim();
        this.tdp = tdp;
        this.supportedRam = new ArrayList<>(supportedRam);
    }

    @Override
    public String getSpecSummary() {
        return "Socket " + socket + ", TDP " + tdp + "W, RAM " + String.join("/", supportedRam);
    }

    @Override
    public String toPrologFacts() {
        StringBuilder sb = new StringBuilder();
        sb.append("cpu('").append(prologId()).append("', '").append(q(getName())).append("', '")
          .append(q(socket)).append("', ").append(tdp).append(").\n");
        for (String type : supportedRam) {
            sb.append("cpu_supported_ram('").append(prologId()).append("', '").append(q(type)).append("').\n");
        }
        return sb.append(commonFacts()).toString();
    }
}
