package sigma_pc.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pesanan rakitan / reservasi. Satu entri di items = satu unit komponen (qty 2 = muncul dua kali). */
public class AssemblyOrder {
    private final String id;
    private final String customer;
    private final List<Component> items;
    private final long assemblyFee;
    private OrderStatus status = OrderStatus.DIRESERVASI;

    public AssemblyOrder(String id, String customer, List<Component> items, long assemblyFee) {
        this.id = id;
        this.customer = customer;
        this.items = new ArrayList<>(items);
        this.assemblyFee = assemblyFee;
    }

    public long totalSell() {
        return items.stream().mapToLong(Component::getSellPrice).sum() + assemblyFee;
    }

    public long totalBuy() {
        return items.stream().mapToLong(Component::getBuyPrice).sum();
    }

    public long margin() {
        return totalSell() - totalBuy();
    }

    /** Jumlah unit per komponen, mis. {C006=1, C101=1}. */
    public Map<Component, Integer> quantities() {
        Map<Component, Integer> result = new LinkedHashMap<>();
        for (Component c : items) result.merge(c, 1, Integer::sum);
        return result;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Component, Integer> e : quantities().entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getKey().getId()).append(" x").append(e.getValue());
        }
        return sb.toString();
    }

    public String getId() { return id; }
    public String getCustomer() { return customer; }
    public List<Component> getItems() { return new ArrayList<>(items); }
    public long getAssemblyFee() { return assemblyFee; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
}
