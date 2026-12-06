package sigmapc.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import sigmapc.exception.AccessDeniedException;
import sigmapc.exception.InsufficientStockException;
import sigmapc.exception.InvalidInputException;
import sigmapc.model.Component;
import sigmapc.model.Reservation;
import sigmapc.repo.Repository;
import sigmapc.user.User;

/** Mengelola inventaris komponen, reservasi, relasi pengganti, dan ekspor fakta Prolog. */
public class InventoryService {
    private final DataStore dataStore;
    private final Repository<Component> components;
    private final Repository<Reservation> reservations;
    private final Map<String, List<String>> substitutes;
    private final Map<String, User> users;
    private final long assemblyFee;
    private int reservationSeq;

    public InventoryService(DataStore dataStore, DataStore.LoadedData loaded) {
        this.dataStore = dataStore;
        this.components = loaded.components;
        this.reservations = loaded.reservations;
        this.substitutes = loaded.substitutes;
        this.users = loaded.users;
        this.assemblyFee = loaded.assemblyFee;
        this.reservationSeq = loaded.reservations.getAll().size();
    }

    public List<Component> getAllComponents() {
        return components.getAll();
    }

    public Component findComponent(String id) throws InvalidInputException {
        Component c = components.findById(id);
        if (c == null) {
            throw new InvalidInputException("Komponen dengan ID '" + id + "' tidak ditemukan.");
        }
        return c;
    }

    public List<Reservation> getAllReservations() {
        return reservations.getAll();
    }

    public Map<String, User> getUsers() {
        return users;
    }

    public long getAssemblyFee() {
        return assemblyFee;
    }

    public void addComponent(Component component) throws InvalidInputException, IOException {
        if (components.findById(component.getId()) != null) {
            throw new InvalidInputException("ID komponen '" + component.getId() + "' sudah terdaftar.");
        }
        components.add(component.getId(), component);
        persist();
    }

    public void stockIn(String id, int qty) throws InvalidInputException, IOException {
        Component c = findComponent(id);
        c.stockIn(qty);
        persist();
    }

    public void stockOut(String id, int qty) throws InvalidInputException, InsufficientStockException, IOException {
        Component c = findComponent(id);
        c.sell(qty);
        persist();
    }

    public Reservation reserve(String componentId, int qty, String customer)
            throws InvalidInputException, InsufficientStockException, IOException {
        Component.validateText(customer, "Nama pelanggan");
        Component c = findComponent(componentId);
        c.reserve(qty);
        reservationSeq++;
        String resId = String.format("res%03d", reservationSeq);
        Reservation reservation = new Reservation(resId, componentId, qty, customer.trim());
        reservations.add(resId, reservation);
        persist();
        return reservation;
    }

    public void updateBuyPrice(User actor, String id, long newBuyPrice)
            throws AccessDeniedException, InvalidInputException, IOException {
        if (!actor.canEditBuyPrice()) {
            throw new AccessDeniedException("Akses ditolak: hanya Admin yang boleh mengubah harga beli.");
        }
        Component c = findComponent(id);
        c.setBuyPrice(newBuyPrice);
        persist();
    }

    public void updateSellPrice(String id, long newSellPrice) throws InvalidInputException, IOException {
        Component c = findComponent(id);
        c.setSellPrice(newSellPrice);
        persist();
    }

    public void addSubstitute(String fromId, String toId) throws InvalidInputException, IOException {
        findComponent(fromId);
        findComponent(toId);
        if (fromId.equals(toId)) {
            throw new InvalidInputException("Komponen tidak dapat menjadi pengganti dirinya sendiri.");
        }
        List<String> targets = substitutes.computeIfAbsent(fromId, k -> new ArrayList<>());
        if (!targets.contains(toId)) {
            targets.add(toId);
            persist();
        }
    }

    /** Mengekspor subset fakta publik ke prolog/facts.pl tanpa data sensitif. */
    public void exportFacts(Path factsPath) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("% Fakta Prolog diekspor otomatis oleh Java (jangan diedit manual)");
        lines.add(":- discontiguous cpu/4, cpu_supported_ram/2, motherboard/4, ram/4, psu/3, price/2, stock/2, direct_substitute/2.");
        for (Component c : components.getAll()) {
            lines.addAll(c.toPrologFacts());
            lines.add(String.format("price('%s', %d).", c.getId(), c.getSellPrice()));
            lines.add(String.format("stock('%s', %d).", c.getId(), c.getQtyAvailable()));
        }
        for (Map.Entry<String, List<String>> entry : substitutes.entrySet()) {
            for (String target : entry.getValue()) {
                lines.add(String.format("direct_substitute('%s', '%s').", entry.getKey(), target));
            }
        }
        lines.add(String.format("assembly_fee(%d).", assemblyFee));
        DataStore.writeAtomically(factsPath, lines);
    }

    private void persist() throws IOException {
        dataStore.save(components, reservations, substitutes, users, assemblyFee);
    }
}
