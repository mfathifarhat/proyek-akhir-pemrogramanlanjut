package sigmapc.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sigmapc.exception.InvalidInputException;
import sigmapc.model.Component;
import sigmapc.model.CpuComponent;
import sigmapc.model.MotherboardComponent;
import sigmapc.model.PsuComponent;
import sigmapc.model.RamComponent;
import sigmapc.model.Reservation;
import sigmapc.repo.Repository;
import sigmapc.user.AdminUser;
import sigmapc.user.SalesUser;
import sigmapc.user.User;

/** Membaca dan menulis seluruh state aplikasi ke file prolog/data.pl secara atomik. */
public class DataStore {
    private static final Pattern CPU_P = Pattern.compile("^cpu\\('([^']*)',\\s*'([^']*)',\\s*'([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern CPU_RAM_P = Pattern.compile("^cpu_supported_ram\\('([^']*)',\\s*'([^']*)'\\)\\.$");
    private static final Pattern MOBO_P = Pattern.compile("^motherboard\\('([^']*)',\\s*'([^']*)',\\s*'([^']*)',\\s*'([^']*)'\\)\\.$");
    private static final Pattern RAM_P = Pattern.compile("^ram\\('([^']*)',\\s*'([^']*)',\\s*'([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern PSU_P = Pattern.compile("^psu\\('([^']*)',\\s*'([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern BUY_P = Pattern.compile("^buy_price\\('([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern SELL_P = Pattern.compile("^sell_price\\('([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern QTY_P = Pattern.compile("^qty\\('([^']*)',\\s*(-?\\d+),\\s*(-?\\d+),\\s*(-?\\d+)\\)\\.$");
    private static final Pattern MIN_P = Pattern.compile("^min_stock\\('([^']*)',\\s*(-?\\d+)\\)\\.$");
    private static final Pattern RES_P = Pattern.compile("^reservation\\('([^']*)',\\s*'([^']*)',\\s*(-?\\d+),\\s*'([^']*)'\\)\\.$");
    private static final Pattern SUB_P = Pattern.compile("^direct_substitute\\('([^']*)',\\s*'([^']*)'\\)\\.$");
    private static final Pattern FEE_P = Pattern.compile("^assembly_fee\\((-?\\d+)\\)\\.$");
    private static final Pattern USER_P = Pattern.compile("^user\\('([^']*)',\\s*'([^']*)',\\s*'([^']*)'\\)\\.$");

    private final Path dataPath;

    public DataStore(Path dataPath) {
        this.dataPath = dataPath;
    }

    public Path getDataPath() {
        return dataPath;
    }

    public static class LoadedData {
        public final Repository<Component> components = new Repository<>();
        public final Repository<Reservation> reservations = new Repository<>();
        public final Map<String, List<String>> substitutes = new LinkedHashMap<>();
        public final Map<String, User> users = new LinkedHashMap<>();
        public long assemblyFee = 250000L;
        public final List<String> warnings = new ArrayList<>();
    }

    private static class SpecDraft {
        String type;
        String id;
        String name;
        String arg3;
        int numArg;
        final List<String> supportedRams = new ArrayList<>();
        long buyPrice = 0;
        long sellPrice = 0;
        int avail = 0;
        int reserved = 0;
        int sold = 0;
        int minStock = 0;
    }

    public LoadedData load() throws IOException {
        LoadedData data = new LoadedData();
        if (!Files.exists(dataPath)) {
            seedDefaults(data);
            save(data.components, data.reservations, data.substitutes, data.users, data.assemblyFee);
            return data;
        }

        Map<String, SpecDraft> drafts = new LinkedHashMap<>();
        List<String> lines = Files.readAllLines(dataPath, StandardCharsets.UTF_8);

        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("%")) {
                continue;
            }
            try {
                if (!parseLine(line, lineNo, drafts, data)) {
                    String msg = "Peringatan data.pl baris " + lineNo + ": format tidak dikenal -> " + line;
                    data.warnings.add(msg);
                    System.err.println(msg);
                }
            } catch (InvalidInputException e) {
                String msg = "Peringatan data.pl baris " + lineNo + ": " + e.getMessage();
                data.warnings.add(msg);
                System.err.println(msg);
            }
        }

        for (SpecDraft d : drafts.values()) {
            if (d.type == null) {
                String msg = "Peringatan data.pl: spesifikasi komponen '" + d.id + "' tidak lengkap, dilewati.";
                data.warnings.add(msg);
                System.err.println(msg);
                continue;
            }
            try {
                Component comp = buildComponent(d);
                data.components.add(comp.getId(), comp);
            } catch (InvalidInputException e) {
                String msg = "Peringatan data.pl komponen '" + d.id + "': " + e.getMessage();
                data.warnings.add(msg);
                System.err.println(msg);
            }
        }
        return data;
    }

    private boolean parseLine(
            String line,
            int lineNo,
            Map<String, SpecDraft> drafts,
            LoadedData data) throws InvalidInputException {
        Matcher m;
        if ((m = CPU_P.matcher(line)).matches()) {
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.type = "CPU";
            d.id = m.group(1);
            d.name = m.group(2);
            d.arg3 = m.group(3);
            d.numArg = Integer.parseInt(m.group(4));
            return true;
        }
        if ((m = CPU_RAM_P.matcher(line)).matches()) {
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.id = m.group(1);
            d.supportedRams.add(m.group(2));
            return true;
        }
        if ((m = MOBO_P.matcher(line)).matches()) {
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.type = "MOBO";
            d.id = m.group(1);
            d.name = m.group(2);
            d.arg3 = m.group(3);
            String ramType = m.group(4);
            d.supportedRams.clear();
            d.supportedRams.add(ramType);
            return true;
        }
        if ((m = RAM_P.matcher(line)).matches()) {
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.type = "RAM";
            d.id = m.group(1);
            d.name = m.group(2);
            d.arg3 = m.group(3);
            d.numArg = Integer.parseInt(m.group(4));
            return true;
        }
        if ((m = PSU_P.matcher(line)).matches()) {
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.type = "PSU";
            d.id = m.group(1);
            d.name = m.group(2);
            d.numArg = Integer.parseInt(m.group(3));
            return true;
        }
        if ((m = BUY_P.matcher(line)).matches()) {
            long val = Long.parseLong(m.group(2));
            Component.validateNonNegative(val, "Harga beli");
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.id = m.group(1);
            d.buyPrice = val;
            return true;
        }
        if ((m = SELL_P.matcher(line)).matches()) {
            long val = Long.parseLong(m.group(2));
            Component.validateNonNegative(val, "Harga jual");
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.id = m.group(1);
            d.sellPrice = val;
            return true;
        }
        if ((m = QTY_P.matcher(line)).matches()) {
            int av = Integer.parseInt(m.group(2));
            int res = Integer.parseInt(m.group(3));
            int sold = Integer.parseInt(m.group(4));
            Component.validateNonNegative(av, "Stok tersedia");
            Component.validateNonNegative(res, "Stok direservasi");
            Component.validateNonNegative(sold, "Stok terjual");
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.id = m.group(1);
            d.avail = av;
            d.reserved = res;
            d.sold = sold;
            return true;
        }
        if ((m = MIN_P.matcher(line)).matches()) {
            int min = Integer.parseInt(m.group(2));
            Component.validateNonNegative(min, "Batas stok minimum");
            SpecDraft d = drafts.computeIfAbsent(m.group(1), k -> new SpecDraft());
            d.id = m.group(1);
            d.minStock = min;
            return true;
        }
        if ((m = RES_P.matcher(line)).matches()) {
            int qty = Integer.parseInt(m.group(3));
            if (qty <= 0) {
                throw new InvalidInputException("Jumlah reservasi harus lebih dari 0.");
            }
            Reservation r = new Reservation(m.group(1), m.group(2), qty, m.group(4));
            data.reservations.add(r.id(), r);
            return true;
        }
        if ((m = SUB_P.matcher(line)).matches()) {
            data.substitutes.computeIfAbsent(m.group(1), k -> new ArrayList<>()).add(m.group(2));
            return true;
        }
        if ((m = FEE_P.matcher(line)).matches()) {
            long fee = Long.parseLong(m.group(1));
            Component.validateNonNegative(fee, "Biaya rakit");
            data.assemblyFee = fee;
            return true;
        }
        if ((m = USER_P.matcher(line)).matches()) {
            String uname = m.group(1);
            String pass = m.group(2);
            String role = m.group(3);
            if ("admin".equalsIgnoreCase(role)) {
                data.users.put(uname, new AdminUser(uname, pass));
            } else if ("sales".equalsIgnoreCase(role)) {
                data.users.put(uname, new SalesUser(uname, pass));
            } else {
                throw new InvalidInputException("Peran user tidak dikenal di baris " + lineNo + ": " + role);
            }
            return true;
        }
        return false;
    }

    private Component buildComponent(SpecDraft d) throws InvalidInputException {
        return switch (d.type) {
            case "CPU" -> new CpuComponent(
                    d.id, d.name, d.buyPrice, d.sellPrice, d.avail, d.reserved, d.sold, d.minStock,
                    d.arg3, d.numArg, d.supportedRams);
            case "MOBO" -> new MotherboardComponent(
                    d.id, d.name, d.buyPrice, d.sellPrice, d.avail, d.reserved, d.sold, d.minStock,
                    d.arg3, d.supportedRams.isEmpty() ? "" : d.supportedRams.get(0));
            case "RAM" -> new RamComponent(
                    d.id, d.name, d.buyPrice, d.sellPrice, d.avail, d.reserved, d.sold, d.minStock,
                    d.arg3, d.numArg);
            case "PSU" -> new PsuComponent(
                    d.id, d.name, d.buyPrice, d.sellPrice, d.avail, d.reserved, d.sold, d.minStock,
                    d.numArg);
            default -> throw new InvalidInputException("Tipe komponen tidak dikenal: " + d.type);
        };
    }

    public void save(
            Repository<Component> components,
            Repository<Reservation> reservations,
            Map<String, List<String>> substitutes,
            Map<String, User> users,
            long assemblyFee) throws IOException {
        if (dataPath.getParent() != null) {
            Files.createDirectories(dataPath.getParent());
        }
        List<String> lines = new ArrayList<>();
        lines.add("% Penyimpanan lengkap SIGMA-PC (dikelola oleh Java DataStore)");

        for (Component c : components.getAll()) {
            lines.addAll(c.toPrologFacts());
            lines.add(String.format("buy_price('%s', %d).", c.getId(), c.getBuyPrice()));
            lines.add(String.format("sell_price('%s', %d).", c.getId(), c.getSellPrice()));
            lines.add(String.format("qty('%s', %d, %d, %d).",
                    c.getId(), c.getQtyAvailable(), c.getQtyReserved(), c.getQtySold()));
            lines.add(String.format("min_stock('%s', %d).", c.getId(), c.getMinStock()));
        }
        for (Reservation r : reservations.getAll()) {
            lines.add(String.format("reservation('%s', '%s', %d, '%s').",
                    r.id(), r.componentId(), r.qty(), r.customer()));
        }
        for (Map.Entry<String, List<String>> entry : substitutes.entrySet()) {
            for (String target : entry.getValue()) {
                lines.add(String.format("direct_substitute('%s', '%s').", entry.getKey(), target));
            }
        }
        lines.add(String.format("assembly_fee(%d).", assemblyFee));
        for (User u : users.values()) {
            lines.add(String.format("user('%s', '%s', '%s').", u.getUsername(), u.getPassword(), u.getRole()));
        }

        writeAtomically(dataPath, lines);
    }

    public static void writeAtomically(Path target, List<String> lines) throws IOException {
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void seedDefaults(LoadedData data) {
        try {
            data.components.add("c001", new CpuComponent("c001", "Intel Core i5-12400", 2100000, 2500000, 4, 0, 1, 2, "LGA1700", 65, List.of("DDR4", "DDR5")));
            data.components.add("c002", new CpuComponent("c002", "AMD Ryzen 5 5600", 1750000, 2100000, 3, 0, 2, 2, "AM4", 65, List.of("DDR4")));
            data.components.add("c003", new CpuComponent("c003", "Intel Core i3-12100", 1400000, 1700000, 5, 0, 0, 2, "LGA1700", 60, List.of("DDR4", "DDR5")));
            data.components.add("c004", new CpuComponent("c004", "AMD Ryzen 5 5500", 1300000, 1600000, 0, 0, 3, 2, "AM4", 65, List.of("DDR4")));

            data.components.add("m001", new MotherboardComponent("m001", "MSI PRO B660M-A", 1600000, 1950000, 3, 0, 1, 2, "LGA1700", "DDR4"));
            data.components.add("m002", new MotherboardComponent("m002", "ASUS Prime B550M-K", 1250000, 1550000, 2, 0, 1, 2, "AM4", "DDR4"));

            data.components.add("r001", new RamComponent("r001", "Corsair Vengeance 8GB", 380000, 500000, 6, 0, 2, 3, "DDR4", 3200));
            data.components.add("r002", new RamComponent("r002", "Kingston Fury 16GB", 650000, 820000, 4, 0, 1, 2, "DDR4", 3200));

            data.components.add("p001", new PsuComponent("p001", "Corsair CV550", 680000, 850000, 4, 0, 1, 2, 550));
            data.components.add("p002", new PsuComponent("p002", "DeepCool PF450", 480000, 620000, 5, 0, 0, 2, 450));
            data.components.add("p003", new PsuComponent("p003", "Generic 200W", 150000, 220000, 2, 0, 0, 1, 200));

            // Rantai pengganti + siklus untuk menguji pencegahan infinite loop
            data.substitutes.put("c004", new ArrayList<>(List.of("c002", "c001")));
            data.substitutes.put("c002", new ArrayList<>(List.of("c004", "c003")));

            data.assemblyFee = 250000L;
            data.users.put("admin", new AdminUser("admin", "password"));
            data.users.put("sales", new SalesUser("sales", "password"));
        } catch (InvalidInputException e) {
            throw new IllegalStateException("Data seed awal tidak valid: " + e.getMessage(), e);
        }
    }
}
