package sigma_pc.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import sigma_pc.model.AssemblyOrder;
import sigma_pc.model.Component;
import sigma_pc.model.OrderStatus;

/** J4: laporan memakai Stream API dan lambda. Hanya membaca data dari InventoryService. */
public class ReportService {
    private final InventoryService inventory;

    public ReportService(InventoryService inventory) {
        this.inventory = inventory;
    }

    /** Komponen diurutkan dari margin per unit terbesar ke terkecil. */
    public List<Component> sortByMargin() {
        return inventory.getComponents().stream()
                .sorted(Comparator.comparingLong(Component::margin).reversed())
                .collect(Collectors.toList());
    }

    /** Komponen yang stok tersedianya sudah mencapai atau di bawah batas minimum. */
    public List<Component> lowStock() {
        return inventory.getComponents().stream()
                .filter(c -> c.getQtyAvailable() <= c.getMinStock())
                .collect(Collectors.toList());
    }

    /** Jumlah yang perlu dibeli agar stok kembali ke 2x batas minimum. */
    public int restockQty(Component c) {
        return Math.max(0, c.getMinStock() * 2 - c.getQtyAvailable());
    }

    public long restockCost(Component c) {
        return restockQty(c) * c.getBuyPrice();
    }

    /** Estimasi total biaya beli ulang seluruh komponen yang stoknya kritis. */
    public long totalRestockCost() {
        return lowStock().stream().mapToLong(this::restockCost).sum();
    }

    /** Total stok tersedia per kategori. */
    public Map<String, Integer> stockByCategory() {
        return inventory.getComponents().stream()
                .collect(Collectors.groupingBy(Component::getCategory, TreeMap::new,
                        Collectors.summingInt(Component::getQtyAvailable)));
    }

    /** Total margin dari pesanan yang sudah SELESAI. */
    public long completedOrderMargin() {
        return inventory.getOrders().stream()
                .filter(o -> o.getStatus() == OrderStatus.SELESAI)
                .mapToLong(AssemblyOrder::margin)
                .sum();
    }
}
