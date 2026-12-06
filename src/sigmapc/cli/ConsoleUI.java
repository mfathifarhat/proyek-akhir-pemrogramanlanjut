package sigmapc.cli;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import sigmapc.exception.AccessDeniedException;
import sigmapc.exception.InsufficientStockException;
import sigmapc.exception.InvalidInputException;
import sigmapc.model.Component;
import sigmapc.model.CpuComponent;
import sigmapc.model.MotherboardComponent;
import sigmapc.model.PsuComponent;
import sigmapc.model.RamComponent;
import sigmapc.model.Reservation;
import sigmapc.service.InventoryService;
import sigmapc.service.PrologBridge;
import sigmapc.service.ReportService;
import sigmapc.user.User;

/** Antarmuka terminal (CLI) berulang untuk Admin Gudang dan Sales/Teknisi. */
public class ConsoleUI {
    private final InventoryService inventory;
    private final ReportService reportService;
    private final PrologBridge prologBridge;
    private final Path factsPath;
    private final Scanner scanner = new Scanner(System.in);

    public ConsoleUI(
            InventoryService inventory,
            ReportService reportService,
            PrologBridge prologBridge,
            Path factsPath) {
        this.inventory = inventory;
        this.reportService = reportService;
        this.prologBridge = prologBridge;
        this.factsPath = factsPath;
    }

    public void start() {
        System.out.println("=== SIGMA-PC: Sistem Inventaris & Manajemen Assembly PC ===");
        while (true) {
            User user = loginLoop();
            if (user == null) {
                System.out.println("Aplikasi ditutup. Sampai jumpa.");
                return;
            }
            sessionLoop(user);
        }
    }

    private User loginLoop() {
        while (true) {
            System.out.println("\n--- Login (ketik 'exit' pada username untuk keluar) ---");
            System.out.print("Username: ");
            String username = scanner.nextLine().trim();
            if ("exit".equalsIgnoreCase(username)) {
                return null;
            }
            System.out.print("Password: ");
            String password = scanner.nextLine();

            User u = inventory.getUsers().get(username);
            if (u != null && u.checkPassword(password)) {
                System.out.println("Login berhasil sebagai " + u.getUsername() + " (" + u.getRole() + ").");
                return u;
            }
            System.out.println("Peringatan: Username atau password salah.");
        }
    }

    private void sessionLoop(User user) {
        while (true) {
            System.out.println("\n--- Menu (" + user.getRole().toUpperCase() + ") ---");
            for (String item : user.getMenu()) {
                System.out.println(item);
            }
            System.out.print("Pilih menu: ");
            String choice = scanner.nextLine().trim();

            try {
                if ("0".equals(choice)) {
                    System.out.println("Logout berhasil.");
                    return;
                }
                if (user.canEditBuyPrice()) {
                    handleAdminChoice(user, choice);
                } else {
                    handleSalesChoice(choice);
                }
            } catch (InvalidInputException | InsufficientStockException | AccessDeniedException | IOException e) {
                System.out.println("Peringatan: " + e.getMessage());
            }
        }
    }

    private void handleAdminChoice(User user, String choice)
            throws InvalidInputException, InsufficientStockException, AccessDeniedException, IOException {
        switch (choice) {
            case "1" -> listComponents(true);
            case "2" -> addComponentFlow();
            case "3" -> stockInFlow();
            case "4" -> stockOutFlow();
            case "5" -> reserveFlow();
            case "6" -> editPriceFlow(user);
            case "7" -> addSubstituteFlow();
            case "8" -> prologMenuFlow();
            case "9" -> showReportsFlow();
            default -> System.out.println("Peringatan: Pilihan menu tidak dikenal.");
        }
    }

    private void handleSalesChoice(String choice)
            throws InvalidInputException, InsufficientStockException, IOException {
        switch (choice) {
            case "1" -> listComponents(false);
            case "2" -> reserveFlow();
            case "3" -> prologMenuFlow();
            default -> System.out.println("Peringatan: Pilihan menu tidak dikenal.");
        }
    }

    private void listComponents(boolean showBuyPrice) {
        List<Component> all = inventory.getAllComponents();
        System.out.println("\nDaftar Komponen:");
        if (showBuyPrice) {
            String[] headers = {"ID", "Nama", "Kategori", "Spesifikasi", "Beli", "Jual", "Tersedia", "Reservasi", "Min"};
            boolean[] right = {false, false, false, false, true, true, true, true, true};
            List<String[]> rows = all.stream().map(c -> new String[]{
                    c.getId(), c.getName(), c.getCategory(), c.getSpecSummary(),
                    formatRp(c.getBuyPrice()), formatRp(c.getSellPrice()),
                    String.valueOf(c.getQtyAvailable()), String.valueOf(c.getQtyReserved()),
                    String.valueOf(c.getMinStock())
            }).toList();
            printTable(headers, rows, right);
        } else {
            String[] headers = {"ID", "Nama", "Kategori", "Spesifikasi", "Harga", "Tersedia", "Reservasi"};
            boolean[] right = {false, false, false, false, true, true, true};
            List<String[]> rows = all.stream().map(c -> new String[]{
                    c.getId(), c.getName(), c.getCategory(), c.getSpecSummary(),
                    formatRp(c.getSellPrice()),
                    String.valueOf(c.getQtyAvailable()), String.valueOf(c.getQtyReserved())
            }).toList();
            printTable(headers, rows, right);
        }
    }

    private void addComponentFlow() throws InvalidInputException, IOException {
        System.out.print("Kategori (CPU/Motherboard/RAM/PSU): ");
        String cat = scanner.nextLine().trim().toUpperCase();
        System.out.print("ID Komponen (mis. c005/m003/r003/p004): ");
        String id = scanner.nextLine().trim();
        System.out.print("Nama: ");
        String name = scanner.nextLine().trim();
        long buy = readLong("Harga beli (Rp): ");
        long sell = readLong("Harga jual (Rp): ");
        int qty = readInt("Stok awal: ");
        int min = readInt("Batas stok minimum: ");

        Component c = switch (cat) {
            case "CPU" -> {
                System.out.print("Socket: ");
                String sock = scanner.nextLine().trim();
                int tdp = readInt("TDP (Watt): ");
                System.out.print("Tipe RAM didukung (pisahkan koma, mis. DDR4,DDR5): ");
                List<String> rams = List.of(scanner.nextLine().split(","));
                yield new CpuComponent(id, name, buy, sell, qty, 0, 0, min, sock, tdp, rams);
            }
            case "MOTHERBOARD" -> {
                System.out.print("Socket: ");
                String sock = scanner.nextLine().trim();
                System.out.print("Tipe RAM: ");
                String ram = scanner.nextLine().trim();
                yield new MotherboardComponent(id, name, buy, sell, qty, 0, 0, min, sock, ram);
            }
            case "RAM" -> {
                System.out.print("Tipe RAM: ");
                String ram = scanner.nextLine().trim();
                int speed = readInt("Kecepatan (MHz): ");
                yield new RamComponent(id, name, buy, sell, qty, 0, 0, min, ram, speed);
            }
            case "PSU" -> {
                int watt = readInt("Daya (Watt): ");
                yield new PsuComponent(id, name, buy, sell, qty, 0, 0, min, watt);
            }
            default -> throw new InvalidInputException("Kategori tidak dikenal: " + cat);
        };
        inventory.addComponent(c);
        System.out.println("Komponen " + id + " berhasil ditambahkan.");
    }

    private void stockInFlow() throws InvalidInputException, IOException {
        System.out.print("ID Komponen: ");
        String id = scanner.nextLine().trim();
        int qty = readInt("Jumlah masuk: ");
        inventory.stockIn(id, qty);
        System.out.println("Stok masuk berhasil dicatat.");
    }

    private void stockOutFlow() throws InvalidInputException, InsufficientStockException, IOException {
        System.out.print("ID Komponen: ");
        String id = scanner.nextLine().trim();
        int qty = readInt("Jumlah keluar: ");
        inventory.stockOut(id, qty);
        System.out.println("Stok keluar berhasil dicatat.");
    }

    private void reserveFlow() throws InvalidInputException, InsufficientStockException, IOException {
        System.out.print("ID Komponen: ");
        String id = scanner.nextLine().trim();
        int qty = readInt("Jumlah reservasi: ");
        System.out.print("Nama pelanggan: ");
        String customer = scanner.nextLine().trim();
        Reservation r = inventory.reserve(id, qty, customer);
        System.out.println("Reservasi berhasil dibuat dengan ID: " + r.id());
    }

    private void editPriceFlow(User user) throws InvalidInputException, AccessDeniedException, IOException {
        System.out.print("ID Komponen: ");
        String id = scanner.nextLine().trim();
        System.out.print("Ubah (1) Harga Beli atau (2) Harga Jual: ");
        String opt = scanner.nextLine().trim();
        long price = readLong("Harga baru (Rp): ");
        if ("1".equals(opt)) {
            inventory.updateBuyPrice(user, id, price);
            System.out.println("Harga beli diperbarui.");
        } else if ("2".equals(opt)) {
            inventory.updateSellPrice(id, price);
            System.out.println("Harga jual diperbarui.");
        } else {
            throw new InvalidInputException("Pilihan tidak valid.");
        }
    }

    private void addSubstituteFlow() throws InvalidInputException, IOException {
        System.out.print("ID Komponen awal: ");
        String fromId = scanner.nextLine().trim();
        System.out.print("ID Komponen pengganti: ");
        String toId = scanner.nextLine().trim();
        inventory.addSubstitute(fromId, toId);
        System.out.println("Relasi pengganti berhasil disimpan.");
    }

    private void prologMenuFlow() throws InvalidInputException, IOException {
        inventory.exportFacts(factsPath);
        System.out.println("\n--- Menu Prolog ---");
        System.out.println("1. Cek Kompatibilitas (CPU, Mobo, RAM, PSU)");
        System.out.println("2. Rekomendasi Rakitan Sesuai Budget");
        System.out.println("3. Cari Pengganti Komponen (Rekursif)");
        System.out.print("Pilih: ");
        String opt = scanner.nextLine().trim();

        switch (opt) {
            case "1" -> {
                System.out.print("ID CPU: ");
                String cpu = scanner.nextLine().trim();
                System.out.print("ID Motherboard: ");
                String mobo = scanner.nextLine().trim();
                System.out.print("ID RAM: ");
                String ram = scanner.nextLine().trim();
                System.out.print("ID PSU: ");
                String psu = scanner.nextLine().trim();
                List<String> issues = prologBridge.checkBuildIssues(cpu, mobo, ram, psu);
                if (issues.isEmpty()) {
                    System.out.println("Hasil: KOMPATIBEL.");
                } else {
                    System.out.println("Hasil: TIDAK KOMPATIBEL. Alasan:");
                    for (String issue : issues) {
                        System.out.println("- " + issue);
                    }
                }
            }
            case "2" -> {
                long budget = readLong("Masukkan budget maksimal (Rp): ");
                List<String[]> builds = prologBridge.findAffordableBuilds(budget);
                if (builds.isEmpty()) {
                    System.out.println("Tidak ada rakitan valid yang tersedia dalam budget " + formatRp(budget) + ".");
                } else {
                    System.out.println("Rekomendasi Rakitan (termasuk biaya rakit " + formatRp(inventory.getAssemblyFee()) + "):");
                    String[] headers = {"No", "CPU", "Motherboard", "RAM", "PSU", "Total Harga"};
                    boolean[] right = {true, false, false, false, false, true};
                    List<String[]> rows = new java.util.ArrayList<>();
                    for (int i = 0; i < builds.size(); i++) {
                        String[] b = builds.get(i);
                        Component cpu = inventory.findComponent(b[0]);
                        Component mobo = inventory.findComponent(b[1]);
                        Component ram = inventory.findComponent(b[2]);
                        Component psu = inventory.findComponent(b[3]);
                        long total = cpu.getSellPrice() + mobo.getSellPrice() + ram.getSellPrice()
                                + psu.getSellPrice() + inventory.getAssemblyFee();
                        rows.add(new String[]{
                                String.valueOf(i + 1),
                                cpu.getId() + " (" + cpu.getName() + ")",
                                mobo.getId() + " (" + mobo.getName() + ")",
                                ram.getId() + " (" + ram.getName() + ")",
                                psu.getId() + " (" + psu.getName() + ")",
                                formatRp(total)
                        });
                    }
                    printTable(headers, rows, right);
                }
            }
            case "3" -> {
                System.out.print("ID Komponen yang habis: ");
                String id = scanner.nextLine().trim();
                List<String> subs = prologBridge.findSubstitutes(id);
                if (subs.isEmpty()) {
                    System.out.println("Tidak ditemukan pengganti yang memiliki stok tersedia.");
                } else {
                    System.out.println("Pengganti tersedia: " + String.join(", ", subs));
                }
            }
            default -> System.out.println("Peringatan: Pilihan tidak dikenal.");
        }
    }

    private void showReportsFlow() {
        System.out.println("\n--- Laporan Margin Tertinggi ---");
        List<String[]> marginRows = reportService.sortByMargin().stream().map(c -> new String[]{
                c.getId(), c.getName(), formatRp(c.getBuyPrice()), formatRp(c.getSellPrice()), formatRp(c.margin())
        }).toList();
        printTable(
                new String[]{"ID", "Nama", "Harga Beli", "Harga Jual", "Margin"},
                marginRows,
                new boolean[]{false, false, true, true, true});

        System.out.println("\n--- Restock Alert (Stok <= MinStock) ---");
        List<Component> low = reportService.lowStock();
        if (low.isEmpty()) {
            System.out.println("Semua komponen di atas batas minimum.");
        } else {
            List<String[]> lowRows = low.stream().map(c -> new String[]{
                    c.getId(), c.getName(),
                    String.valueOf(c.getQtyAvailable()),
                    String.valueOf(c.getMinStock()),
                    formatRp(c.getBuyPrice() * ReportService.DEFAULT_RESTOCK_QTY)
            }).toList();
            printTable(
                    new String[]{"ID", "Nama", "Tersedia", "Min", "Est. Restock (" + ReportService.DEFAULT_RESTOCK_QTY + " unit)"},
                    lowRows,
                    new boolean[]{false, false, true, true, true});
            System.out.println("Total Estimasi Biaya Restock: " + formatRp(reportService.restockCost()));
        }
    }

    private String formatRp(long amount) {
        return "Rp" + String.format("%,d", amount).replace(',', '.');
    }

    private void printTable(String[] headers, List<String[]> rows, boolean[] rightAlign) {
        int cols = headers.length;
        int[] widths = new int[cols];
        for (int c = 0; c < cols; c++) {
            widths[c] = headers[c].length();
        }
        for (String[] row : rows) {
            for (int c = 0; c < cols; c++) {
                widths[c] = Math.max(widths[c], row[c].length());
            }
        }
        StringBuilder border = new StringBuilder("+");
        for (int w : widths) {
            border.append("-".repeat(w + 2)).append("+");
        }
        String sep = border.toString();
        System.out.println(sep);
        printRow(headers, widths, new boolean[cols]);
        System.out.println(sep);
        for (String[] row : rows) {
            printRow(row, widths, rightAlign);
        }
        System.out.println(sep);
    }

    private void printRow(String[] cells, int[] widths, boolean[] rightAlign) {
        StringBuilder sb = new StringBuilder("|");
        for (int c = 0; c < cells.length; c++) {
            String fmt = rightAlign[c] ? " %" + widths[c] + "s |" : " %-" + widths[c] + "s |";
            sb.append(String.format(fmt, cells[c]));
        }
        System.out.println(sb);
    }

    private int readInt(String prompt) throws InvalidInputException {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Input '" + raw + "' harus berupa bilangan bulat.");
        }
    }

    private long readLong(String prompt) throws InvalidInputException {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Input '" + raw + "' harus berupa angka.");
        }
    }
}
