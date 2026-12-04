package sigma_pc.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import sigma_pc.exception.AccessDeniedException;
import sigma_pc.exception.InvalidInputException;
import sigma_pc.exception.PrologException;
import sigma_pc.model.*;
import sigma_pc.repository.Repository;

/** Semua aturan bisnis gudang: stok, reservasi, pesanan, relasi pengganti, dan ekspor fakta Prolog. */
public class InventoryService {
    private final Repository<Component> components = new Repository<>();
    private final Repository<AssemblyOrder> orders = new Repository<>();
    private final Map<String, List<String>> substitutes = new LinkedHashMap<>();
    private final long assemblyFee;
    private int orderSeq = 0;

    public InventoryService(long assemblyFee) {
        this.assemblyFee = assemblyFee;
    }

    // ---------- J1: CRUD komponen (Admin) ----------
    public void addComponent(User actor, Component c) {
        requireAdmin(actor, "menambah komponen");
        components.add(c.getId(), c);
    }

    /** Mengubah nama, harga beli, harga jual, stok minimum. Harga beli hanya boleh oleh Admin (Business rule 3). */
    public void updateComponent(User actor, String id, String name, long buyPrice, long sellPrice, int minStock) {
        Component c = require(id);
        if (buyPrice != c.getBuyPrice() && !actor.canEditBuyPrice()) {
            throw new AccessDeniedException("Hanya Admin yang boleh mengubah harga beli");
        }
        requireAdmin(actor, "mengubah komponen");
        c.setName(name);
        c.setBuyPrice(buyPrice);
        c.setSellPrice(sellPrice);
        c.setMinStock(minStock);
    }

    public void removeComponent(User actor, String id) {
        requireAdmin(actor, "menghapus komponen");
        Component c = require(id);
        if (c.getQtyReserved() > 0) {
            throw new InvalidInputException("Komponen " + c.getId() + " masih punya stok direservasi, tidak bisa dihapus");
        }
        components.remove(c.getId());
        substitutes.remove(c.getId());
        substitutes.values().forEach(list -> list.remove(c.getId()));
    }

    // ---------- J2: stok masuk / keluar ----------
    public void stockIn(User actor, String id, int qty) {
        requireAdmin(actor, "mencatat stok masuk");
        require(id).stockIn(qty);
    }

    public void stockOut(String id, int qty) {
        require(id).sell(qty);
    }

    // ---------- J2: reservasi (atomic: gagal satu = batal semua) ----------
    public AssemblyOrder reserveOrder(String customer, Map<String, Integer> lines) {
        if (customer == null || customer.trim().isEmpty()) throw new InvalidInputException("Nama pelanggan tidak boleh kosong");
        if (lines.isEmpty()) throw new InvalidInputException("Pilih minimal satu komponen");

        Map<Component, Integer> done = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, Integer> line : lines.entrySet()) {
                Component c = require(line.getKey());
                c.reserve(line.getValue());          // bisa melempar InsufficientStockException
                done.put(c, line.getValue());
            }
        } catch (RuntimeException e) {
            done.forEach(Component::release);        // kembalikan yang sudah terlanjur direservasi
            throw e;
        }

        List<Component> items = new ArrayList<>();
        done.forEach((c, qty) -> { for (int i = 0; i < qty; i++) items.add(c); });
        AssemblyOrder order = new AssemblyOrder(String.format("RSV-%03d", ++orderSeq), customer.trim(), items, assemblyFee);
        orders.add(order.getId(), order);
        return order;
    }

    public void completeOrder(String orderId) {
        AssemblyOrder o = requireOpenOrder(orderId);
        o.quantities().forEach(Component::confirmSale);
        o.setStatus(OrderStatus.SELESAI);
    }

    public void cancelOrder(String orderId) {
        AssemblyOrder o = requireOpenOrder(orderId);
        o.quantities().forEach(Component::release);
        o.setStatus(OrderStatus.DIBATALKAN);
    }

    // ---------- relasi pengganti (Admin) ----------
    public void addSubstitute(User actor, String fromId, String toId) {
        requireAdmin(actor, "mengatur relasi pengganti");
        Component from = require(fromId);
        Component to = require(toId);
        if (from == to) throw new InvalidInputException("Komponen tidak bisa menggantikan dirinya sendiri");
        List<String> list = substitutes.computeIfAbsent(from.getId(), k -> new ArrayList<>());
        if (!list.contains(to.getId())) list.add(to.getId());
    }

    // ---------- query ----------
    public Component require(String id) {
        return components.findById(Component.normalizeId(id))
                .orElseThrow(() -> new InvalidInputException("Komponen " + id + " tidak ditemukan"));
    }

    public List<Component> getComponents() {
        return components.getAll().stream()
                .sorted(Comparator.comparing(Component::getId))
                .collect(Collectors.toList());
    }

    public List<Component> getComponentsByCategory(String category) {
        return components.getAll().stream()
                .filter(c -> c.getCategory().equals(category))
                .sorted(Comparator.comparing(Component::getId))
                .collect(Collectors.toList());
    }

    public List<AssemblyOrder> getOrders() {
        return orders.getAll();
    }

    public long getAssemblyFee() {
        return assemblyFee;
    }

    // ---------- ekspor fakta ke Prolog ----------
    /** Menulis ulang facts.pl dari data Java, sehingga Prolog selalu memakai stok dan harga terbaru. */
    public void exportFacts(Path file) {
        StringBuilder sb = new StringBuilder();
        sb.append("% FILE INI DIBUAT OTOMATIS OLEH JAVA (InventoryService.exportFacts). JANGAN DIEDIT MANUAL.\n");
        String preds = "cpu/4, cpu_supported_ram/2, motherboard/4, ram/4, psu/3, stock/2, price/2, direct_substitute/2";
        sb.append(":- dynamic ").append(preds).append(", assembly_fee/1.\n");
        sb.append(":- discontiguous ").append(preds).append(".\n\n");
        sb.append("assembly_fee(").append(assemblyFee).append(").\n\n");
        for (Component c : getComponents()) sb.append(c.toPrologFacts());
        sb.append("\n");
        substitutes.forEach((from, list) -> list.forEach(to ->
                sb.append("direct_substitute('").append(from.toLowerCase()).append("', '").append(to.toLowerCase()).append("').\n")));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new PrologException("Gagal menulis " + file + ": " + e.getMessage());
        }
    }

    // ---------- helper privat ----------
    private void requireAdmin(User actor, String action) {
        if (actor == null || !actor.canEditBuyPrice()) {
            throw new AccessDeniedException("Hanya Admin yang boleh " + action);
        }
    }

    private AssemblyOrder requireOpenOrder(String orderId) {
        AssemblyOrder o = orders.findById(orderId)
                .orElseThrow(() -> new InvalidInputException("Pesanan " + orderId + " tidak ditemukan"));
        if (o.getStatus() != OrderStatus.DIRESERVASI) {
            throw new InvalidInputException("Pesanan " + orderId + " sudah " + o.getStatus());
        }
        return o;
    }
}
