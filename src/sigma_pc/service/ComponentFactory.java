package sigma_pc.service;

import java.util.ArrayList;
import java.util.List;
import sigma_pc.exception.InvalidInputException;
import sigma_pc.model.*;

/** Membuat objek Component yang tepat dari kategori dan isian form. */
public final class ComponentFactory {
    private ComponentFactory() {}

    /**
     * Arti spec1..spec3 per kategori:
     * CPU  = socket, TDP, tipe RAM didukung (pisah koma)
     * MOTHERBOARD = socket, tipe RAM, -
     * RAM  = tipe, kapasitas GB, kecepatan MHz
     * PSU  = daya watt, -, -
     */
    public static Component create(String category, String id, String name, long buy, long sell,
                                   int qty, int min, String spec1, String spec2, String spec3) {
        switch (category) {
            case Component.CPU:
                List<String> rams = new ArrayList<>();
                for (String s : spec3.split(",")) if (!s.trim().isEmpty()) rams.add(s.trim().toUpperCase());
                return new CpuComponent(id, name, buy, sell, qty, min, spec1, Input.parseInt(spec2, "TDP"), rams);
            case Component.MOTHERBOARD:
                return new MotherboardComponent(id, name, buy, sell, qty, min, spec1, spec2.toUpperCase());
            case Component.RAM:
                return new RamComponent(id, name, buy, sell, qty, min, spec1.toUpperCase(),
                        Input.parseInt(spec2, "Kapasitas"), Input.parseInt(spec3, "Kecepatan"));
            case Component.PSU:
                return new PsuComponent(id, name, buy, sell, qty, min, Input.parseInt(spec1, "Daya"));
            default:
                throw new InvalidInputException("Kategori tidak dikenal: " + category);
        }
    }
}
