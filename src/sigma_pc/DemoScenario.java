package sigma_pc;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import sigma_pc.exception.InsufficientStockException;
import sigma_pc.model.AssemblyOrder;
import sigma_pc.model.Component;
import sigma_pc.model.User;
import sigma_pc.prolog.PrologBridge;
import sigma_pc.service.AuthService;
import sigma_pc.service.InventoryService;
import sigma_pc.service.ReportService;
import sigma_pc.service.SeedData;

/** Menjalankan "Skenario Java" dan "simulasi Java + Prolog" dari LKM tanpa GUI (untuk uji cepat). */
public class DemoScenario {
    public static void main(String[] args) {
        InventoryService inv = new InventoryService(250000);
        AuthService auth = new AuthService();
        SeedData.load(inv, auth);
        Path prologDir = Paths.get(System.getProperty("prolog.dir", "prolog"));
        PrologBridge prolog = new PrologBridge(prologDir, inv, System.getProperty("swipl", "swipl"));
        ReportService report = new ReportService(inv);

        System.out.println("== 1. Teknisi login ==");
        User teknisi = auth.login("teknisi", "teknisi123");
        System.out.println("Login sebagai " + teknisi.getRole() + ", menu: " + teknisi.getMenu()
                + ", boleh ubah harga beli? " + teknisi.canEditBuyPrice());

        System.out.println("\n== 2. Pelanggan A minta C006, C101, C201, C302 (C101 diminta 2) ==");
        Map<String, Integer> lines = new LinkedHashMap<>();
        lines.put("C006", 1); lines.put("C101", 2); lines.put("C201", 1); lines.put("C302", 1);
        try {
            inv.reserveOrder("Pelanggan A", lines);
        } catch (InsufficientStockException e) {
            System.out.println("ERROR: " + e.getMessage());
            System.out.println("Stok C006 setelah gagal (harus tetap 3): " + inv.require("C006").getQtyAvailable());
        }

        System.out.println("\n== 3. Ulangi dengan C101 x1 ==");
        lines.put("C101", 1);
        AssemblyOrder a = inv.reserveOrder("Pelanggan A", lines);
        Component c101 = inv.require("C101");
        System.out.println("Reservasi " + a.getId() + " berhasil. C101: tersedia=" + c101.getQtyAvailable()
                + ", direservasi=" + c101.getQtyReserved());
        try {
            Map<String, Integer> b = new LinkedHashMap<>();
            b.put("C101", 1);
            inv.reserveOrder("Pelanggan B", b);
        } catch (InsufficientStockException e) {
            System.out.println("Pelanggan B ditolak: " + e.getMessage());
        }

        System.out.println("\n== 4. Admin membuka laporan ==");
        System.out.println("Urut margin:");
        report.sortByMargin().forEach(c -> System.out.printf("  %s %-24s margin %,d%n", c.getId(), c.getName(), c.margin()));
        System.out.println("Restock alert:");
        report.lowStock().forEach(c -> System.out.printf("  %s tersedia=%d min=%d beli %d unit = %,d%n",
                c.getId(), c.getQtyAvailable(), c.getMinStock(), report.restockQty(c), report.restockCost(c)));
        System.out.printf("Total estimasi restock: %,d%n", report.totalRestockCost());

        System.out.println("\n== 5. Java -> Prolog ==");
        System.out.println("valid_build(C006,C101,C201,C302) = " + prolog.isValidBuild("C006", "C101", "C201", "C302"));
        System.out.println("valid_build(C004,C101,C201,C302) = " + prolog.isValidBuild("C004", "C101", "C201", "C302"));
        System.out.println("Alasan C004,C101,C201,C301: " + prolog.buildIssues("C004", "C101", "C201", "C301"));
        System.out.println("Pengganti C004: " + prolog.substitutes("C004"));
        System.out.println("Rekomendasi budget 7.000.000 (stok terbaru, C101 sudah habis): "
                + prolog.affordableBuilds(7000000).size() + " solusi");
        prolog.affordableBuilds(4500000).forEach(ids -> System.out.println("  budget 4,5jt -> " + ids));
    }
}
