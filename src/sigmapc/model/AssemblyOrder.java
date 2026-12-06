package sigmapc.model;

import java.util.List;

/** Pesanan rakitan PC beserta perhitungan total harga jual, beli, dan margin. */
public class AssemblyOrder {
    private final String id;
    private final String customer;
    private final List<Component> components;
    private final long assemblyFee;

    public AssemblyOrder(String id, String customer, List<Component> components, long assemblyFee) {
        this.id = id;
        this.customer = customer;
        this.components = List.copyOf(components);
        this.assemblyFee = assemblyFee;
    }

    // Getter dan setter
    public String getId() { return id; }
    public String getCustomer() { return customer; }
    public List<Component> getComponents() { return components; }
    public long getAssemblyFee() { return assemblyFee; }

    public long totalSell() {
        return components.stream().mapToLong(Component::getSellPrice).sum() + assemblyFee;
    }

    public long totalBuy() {
        return components.stream().mapToLong(Component::getBuyPrice).sum();
    }

    public long margin() {
        return totalSell() - totalBuy();
    }
}
