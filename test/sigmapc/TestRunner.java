package sigmapc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import sigmapc.exception.AccessDeniedException;
import sigmapc.exception.InsufficientStockException;
import sigmapc.exception.InvalidInputException;
import sigmapc.model.Component;
import sigmapc.model.CpuComponent;
import sigmapc.model.Reservation;
import sigmapc.service.DataStore;
import sigmapc.service.InventoryService;
import sigmapc.service.PrologBridge;
import sigmapc.service.ReportService;
import sigmapc.user.User;

/** Pengujian otomatis berbasis main untuk fitur Java dan integrasi Prolog. */
public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        Path tmpDir = Files.createTempDirectory("sigmapc-test");
        try {
            test1ReserveExceedsStock(tmpDir);
            test2ValidReserveCreatesIdAndReducesStock(tmpDir);
            test3SecondCustomerRejectedWhenOutOfStock(tmpDir);
            test4NegativePriceOrStockRejected(tmpDir);
            test5SalesCannotEditBuyPrice(tmpDir);
            test6SaveAndReloadDataPlIdentical(tmpDir);
            test7CorruptDataPlLineSkippedWithoutCrash(tmpDir);
            test8ExportedFactsExcludeSensitiveData(tmpDir);
            test9MarginReportSortedAndRestockBoundary(tmpDir);
            test10PrologBridgeEndToEnd(tmpDir);
        } finally {
            deleteRecursively(tmpDir);
        }

        System.out.printf("%nRingkasan Uji: %d PASS, %d FAIL%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static InventoryService freshInventory(Path dir, String name) throws Exception {
        Path dataPath = dir.resolve(name + ".pl");
        DataStore store = new DataStore(dataPath);
        return new InventoryService(store, store.load());
    }

    private static void test1ReserveExceedsStock(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t1");
        int before = inv.findComponent("m002").getQtyAvailable(); // seed = 2
        try {
            inv.reserve("m002", before + 1, "Pelanggan A");
            fail("test1ReserveExceedsStock", "Seharusnya melempar InsufficientStockException");
        } catch (InsufficientStockException e) {
            check("test1ReserveExceedsStock", inv.findComponent("m002").getQtyAvailable() == before);
        }
    }

    private static void test2ValidReserveCreatesIdAndReducesStock(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t2");
        int before = inv.findComponent("m001").getQtyAvailable(); // seed = 3
        Reservation r = inv.reserve("m001", 1, "Pelanggan A");
        boolean ok = r.id() != null && !r.id().isEmpty()
                && inv.findComponent("m001").getQtyAvailable() == before - 1
                && inv.findComponent("m001").getQtyReserved() == 1;
        check("test2ValidReserveCreatesIdAndReducesStock", ok);
    }

    private static void test3SecondCustomerRejectedWhenOutOfStock(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t3");
        int avail = inv.findComponent("m002").getQtyAvailable(); // 2
        inv.reserve("m002", avail, "Pelanggan A");
        try {
            inv.reserve("m002", 1, "Pelanggan B");
            fail("test3SecondCustomerRejectedWhenOutOfStock", "Seharusnya menolak pelanggan kedua");
        } catch (InsufficientStockException e) {
            check("test3SecondCustomerRejectedWhenOutOfStock", inv.findComponent("m002").getQtyAvailable() == 0);
        }
    }

    private static void test4NegativePriceOrStockRejected(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t4");
        boolean priceRejected = false;
        boolean stockRejected = false;
        try {
            inv.updateSellPrice("c001", -1000);
        } catch (InvalidInputException e) {
            priceRejected = true;
        }
        try {
            new CpuComponent("c999", "Test CPU", 100, 200, -1, 0, 0, 1, "LGA1700", 65, List.of("DDR4"));
        } catch (InvalidInputException e) {
            stockRejected = true;
        }
        check("test4NegativePriceOrStockRejected", priceRejected && stockRejected);
    }

    private static void test5SalesCannotEditBuyPrice(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t5");
        User sales = inv.getUsers().get("sales");
        try {
            inv.updateBuyPrice(sales, "c001", 1900000);
            fail("test5SalesCannotEditBuyPrice", "Seharusnya melempar AccessDeniedException");
        } catch (AccessDeniedException e) {
            check("test5SalesCannotEditBuyPrice", true);
        }
    }

    private static void test6SaveAndReloadDataPlIdentical(Path dir) throws Exception {
        Path dataPath = dir.resolve("t6.pl");
        DataStore store1 = new DataStore(dataPath);
        InventoryService inv1 = new InventoryService(store1, store1.load());
        inv1.stockIn("c001", 2);
        inv1.reserve("m001", 1, "Budi");

        DataStore store2 = new DataStore(dataPath);
        InventoryService inv2 = new InventoryService(store2, store2.load());
        boolean ok = inv2.findComponent("c001").getQtyAvailable() == inv1.findComponent("c001").getQtyAvailable()
                && inv2.findComponent("m001").getQtyReserved() == 1
                && inv2.getAllReservations().size() == 1
                && inv2.getAllComponents().size() == inv1.getAllComponents().size();
        check("test6SaveAndReloadDataPlIdentical", ok);
    }

    private static void test7CorruptDataPlLineSkippedWithoutCrash(Path dir) throws Exception {
        Path dataPath = dir.resolve("t7.pl");
        List<String> lines = List.of(
                "% komentar aman",
                "baris_rusak_tanpa_format.",
                "cpu('c001', 'Intel Core i5-12400', 'LGA1700', 65).",
                "cpu_supported_ram('c001', 'DDR4').",
                "buy_price('c001', -500).",
                "sell_price('c001', 2500000).",
                "qty('c001', 4, 0, 1).",
                "min_stock('c001', 2)."
        );
        Files.write(dataPath, lines, StandardCharsets.UTF_8);
        DataStore store = new DataStore(dataPath);
        DataStore.LoadedData loaded = store.load();
        boolean ok = loaded.warnings.size() == 2
                && loaded.components.findById("c001") != null
                && loaded.components.findById("c001").getBuyPrice() == 0;
        check("test7CorruptDataPlLineSkippedWithoutCrash", ok);
    }

    private static void test8ExportedFactsExcludeSensitiveData(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t8");
        inv.reserve("m001", 1, "Andi");
        Path factsPath = dir.resolve("facts_t8.pl");
        inv.exportFacts(factsPath);
        String content = Files.readString(factsPath, StandardCharsets.UTF_8);
        boolean clean = !content.contains("buy_price(")
                && !content.contains("reservation(")
                && !content.contains("min_stock(")
                && !content.contains("user(")
                && content.contains("price('c001', 2500000).")
                && content.contains("stock('c004', 0).");
        check("test8ExportedFactsExcludeSensitiveData", clean);
    }

    private static void test9MarginReportSortedAndRestockBoundary(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t9");
        ReportService report = new ReportService(inv);
        List<Component> sorted = report.sortByMargin();
        boolean sortedDesc = true;
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i - 1).margin() < sorted.get(i).margin()) {
                sortedDesc = false;
                break;
            }
        }
        // Di seed, m002 memiliki qtyAvailable == minStock (2 == 2) dan c004 (0 <= 2)
        List<Component> low = report.lowStock();
        boolean includesBoundary = low.stream().anyMatch(c -> "m002".equals(c.getId()))
                && low.stream().anyMatch(c -> "c004".equals(c.getId()));
        long expectedCost = (1300000L + 1250000L) * ReportService.DEFAULT_RESTOCK_QTY;
        check("test9MarginReportSortedAndRestockBoundary",
                sortedDesc && includesBoundary && report.restockCost() == expectedCost);
    }

    private static void test10PrologBridgeEndToEnd(Path dir) throws Exception {
        InventoryService inv = freshInventory(dir, "t10");
        Path factsPath = dir.resolve("facts_t10.pl");
        inv.exportFacts(factsPath);
        PrologBridge bridge = new PrologBridge(Path.of("prolog", "knowledge_base.pl"), factsPath);

        boolean q1Valid = bridge.checkBuildIssues("c001", "m001", "r001", "p001").isEmpty();
        List<String> q3Issues = bridge.checkBuildIssues("c002", "m001", "r001", "p001");
        List<String[]> q4Builds = bridge.findAffordableBuilds(5500000L);
        List<String> q5Subs = bridge.findSubstitutes("c004");

        boolean ok = q1Valid
                && q3Issues.stream().anyMatch(s -> s.contains("Socket"))
                && q4Builds.size() >= 2
                && q5Subs.contains("c002")
                && q5Subs.contains("c003");
        check("test10PrologBridgeEndToEnd", ok);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void fail(String name, String reason) {
        failed++;
        System.out.println("[FAIL] " + name + " -> " + reason);
    }

    private static void deleteRecursively(Path dir) throws Exception {
        if (Files.exists(dir)) {
            try (var stream = Files.walk(dir)) {
                stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }
}
