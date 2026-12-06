package sigmapc.service;

import java.util.Comparator;
import java.util.List;
import sigmapc.model.Component;

/** Menyediakan laporan margin dan kebutuhan restock menggunakan Java Stream. */
public class ReportService {
    // shortcut: jumlah restock tetap per komponen; bisa diganti target stok per komponen bila dibutuhkan
    public static final int DEFAULT_RESTOCK_QTY = 5;

    private final InventoryService inventory;

    public ReportService(InventoryService inventory) {
        this.inventory = inventory;
    }

    public List<Component> sortByMargin() {
        return inventory.getAllComponents().stream()
                .sorted(Comparator.comparingLong(Component::margin).reversed())
                .toList();
    }

    public List<Component> lowStock() {
        return inventory.getAllComponents().stream()
                .filter(c -> c.getQtyAvailable() <= c.getMinStock())
                .toList();
    }

    public long restockCost() {
        return inventory.getAllComponents().stream()
                .filter(c -> c.getQtyAvailable() <= c.getMinStock())
                .mapToLong(c -> c.getBuyPrice() * DEFAULT_RESTOCK_QTY)
                .sum();
    }
}
