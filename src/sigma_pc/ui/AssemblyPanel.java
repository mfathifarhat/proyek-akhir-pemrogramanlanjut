package sigma_pc.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import sigma_pc.exception.InvalidInputException;
import sigma_pc.model.AssemblyOrder;
import sigma_pc.model.Component;
import sigma_pc.prolog.PrologBridge;
import sigma_pc.service.Input;
import sigma_pc.service.InventoryService;

/** Fitur Prolog: cek kompatibilitas (P1, P2), rekomendasi sesuai budget (P3), dan pengganti (P4). */
class AssemblyPanel extends RefreshablePanel {
    private final InventoryService inv;
    private final PrologBridge prolog;

    private final JComboBox<Component> cpuBox = new JComboBox<>();
    private final JComboBox<Component> mbBox = new JComboBox<>();
    private final JComboBox<Component> ramBox = new JComboBox<>();
    private final JComboBox<Component> psuBox = new JComboBox<>();
    private final JComboBox<Component> subBox = new JComboBox<>();
    private final JTextField customer = new JTextField(14);
    private final JTextField budget = new JTextField("7000000", 10);
    private final JTextArea log = new JTextArea(7, 40);
    private final DefaultTableModel recModel = UiUtil.readOnlyModel("CPU", "Motherboard", "RAM", "PSU", "Total Harga", "Margin");
    private final JTable recTable = UiUtil.table(recModel);
    private final List<List<String>> solutions = new ArrayList<>();

    AssemblyPanel(InventoryService inv, PrologBridge prolog) {
        this.inv = inv;
        this.prolog = prolog;
        setLayout(new BorderLayout(6, 6));

        for (JComboBox<Component> box : java.util.Arrays.asList(cpuBox, mbBox, ramBox, psuBox, subBox)) {
            box.setRenderer(new UiUtil.StockRenderer());
        }

        // --- atas: pilih komponen, cek, reservasi ---
        JPanel pick = new JPanel();
        pick.setLayout(new BoxLayout(pick, BoxLayout.Y_AXIS));
        pick.setBorder(BorderFactory.createTitledBorder("1. Susun rakitan dan cek kompatibilitas (Prolog)"));
        pick.add(UiUtil.row(new JLabel("CPU"), cpuBox, new JLabel("Motherboard"), mbBox));
        pick.add(UiUtil.row(new JLabel("RAM"), ramBox, new JLabel("PSU"), psuBox));
        JButton check = new JButton("Cek Kompatibilitas");
        JButton reserve = new JButton("Reservasi Rakitan");
        check.addActionListener(e -> UiUtil.run(this, this::checkCompatibility));
        reserve.addActionListener(e -> UiUtil.run(this, this::reserveBuild));
        pick.add(UiUtil.row(check, new JLabel("Nama pelanggan"), customer, reserve));

        // --- tengah: rekomendasi ---
        JPanel rec = new JPanel(new BorderLayout());
        rec.setBorder(BorderFactory.createTitledBorder("2. Rekomendasi rakitan dari stok sesuai budget (Prolog, backtracking)"));
        JButton search = new JButton("Cari Rekomendasi");
        JButton use = new JButton("Pakai Pilihan");
        search.addActionListener(e -> UiUtil.run(this, this::recommend));
        use.addActionListener(e -> UiUtil.run(this, this::useSelectedSolution));
        rec.add(UiUtil.row(new JLabel("Budget (Rp)"), budget, search, use), BorderLayout.NORTH);
        rec.add(new JScrollPane(recTable), BorderLayout.CENTER);

        // --- bawah: pengganti + log ---
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("3. Cari pengganti komponen (Prolog, rekursi) dan hasil"));
        JButton sub = new JButton("Cari Pengganti");
        sub.addActionListener(e -> UiUtil.run(this, this::findSubstitute));
        bottom.add(UiUtil.row(new JLabel("Komponen"), subBox, sub), BorderLayout.NORTH);
        log.setEditable(false);
        bottom.add(new JScrollPane(log), BorderLayout.CENTER);

        add(pick, BorderLayout.NORTH);
        add(rec, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    void refresh() {
        fill(cpuBox, Component.CPU);
        fill(mbBox, Component.MOTHERBOARD);
        fill(ramBox, Component.RAM);
        fill(psuBox, Component.PSU);
        Object selected = subBox.getSelectedItem();
        subBox.removeAllItems();
        for (Component c : inv.getComponents()) subBox.addItem(c);
        if (selected != null) subBox.setSelectedItem(selected);
    }

    private void fill(JComboBox<Component> box, String category) {
        Object selected = box.getSelectedItem();
        box.removeAllItems();
        for (Component c : inv.getComponentsByCategory(category)) box.addItem(c);
        if (selected != null) box.setSelectedItem(selected);
    }

    private String idOf(JComboBox<Component> box, String label) {
        Component c = (Component) box.getSelectedItem();
        if (c == null) throw new InvalidInputException("Belum ada komponen " + label + " di gudang");
        return c.getId();
    }

    private List<String> currentIds() {
        List<String> ids = new ArrayList<>();
        ids.add(idOf(cpuBox, "CPU"));
        ids.add(idOf(mbBox, "motherboard"));
        ids.add(idOf(ramBox, "RAM"));
        ids.add(idOf(psuBox, "PSU"));
        return ids;
    }

    private AssemblyOrder preview(List<String> ids) {
        List<Component> items = new ArrayList<>();
        for (String id : ids) items.add(inv.require(id));
        return new AssemblyOrder("PREVIEW", "-", items, inv.getAssemblyFee());
    }

    /** @return true jika kompatibel; jika tidak, alasan dari Prolog dicetak di log. */
    private boolean checkCompatibility() {
        List<String> ids = currentIds();
        log.setText("");
        if (prolog.isValidBuild(ids.get(0), ids.get(1), ids.get(2), ids.get(3))) {
            AssemblyOrder o = preview(ids);
            log.append("KOMPATIBEL: " + String.join(", ", ids) + "\n");
            log.append("Total harga (termasuk jasa rakit " + UiUtil.rupiah(inv.getAssemblyFee()) + "): " + UiUtil.rupiah(o.totalSell())
                    + " | Margin: " + UiUtil.rupiah(o.margin()) + "\n");
            for (String id : ids) {
                Component c = inv.require(id);
                if (c.getQtyAvailable() == 0) log.append("Perhatian: stok " + id + " habis. Gunakan 'Cari Pengganti'.\n");
            }
            return true;
        }
        log.append("TIDAK KOMPATIBEL. Alasan:\n");
        for (String reason : prolog.buildIssues(ids.get(0), ids.get(1), ids.get(2), ids.get(3))) {
            log.append(" - " + reason + "\n");
        }
        return false;
    }

    private void reserveBuild() {
        if (!checkCompatibility()) {
            throw new InvalidInputException("Rakitan tidak kompatibel, tidak bisa direservasi. Lihat alasan di bagian hasil.");
        }
        Map<String, Integer> lines = new LinkedHashMap<>();
        for (String id : currentIds()) lines.put(id, 1);
        AssemblyOrder order = inv.reserveOrder(customer.getText(), lines);
        log.append("Reservasi " + order.getId() + " untuk " + order.getCustomer() + " berhasil dibuat.\n");
        refresh();
    }

    private void recommend() {
        long amount = Input.parseLong(budget.getText(), "Budget");
        if (amount <= 0) throw new InvalidInputException("Budget harus lebih dari 0");
        List<List<String>> found = new ArrayList<>(prolog.affordableBuilds(amount));
        found.sort(Comparator.comparingLong(ids -> preview(ids).totalSell()));
        solutions.clear();
        solutions.addAll(found);
        recModel.setRowCount(0);
        for (List<String> ids : found) {
            AssemblyOrder o = preview(ids);
            recModel.addRow(new Object[]{label(ids.get(0)), label(ids.get(1)), label(ids.get(2)), label(ids.get(3)),
                    UiUtil.rupiah(o.totalSell()), UiUtil.rupiah(o.margin())});
        }
        log.setText(found.isEmpty()
                ? "Tidak ada rakitan valid dari stok yang muat dalam budget " + UiUtil.rupiah(amount) + ".\n"
                : "Ditemukan " + found.size() + " rakitan valid dengan stok tersedia (diurutkan dari total termurah).\n");
    }

    private String label(String id) {
        return id + " " + inv.require(id).getName();
    }

    private void useSelectedSolution() {
        int row = recTable.getSelectedRow();
        if (row < 0) throw new InvalidInputException("Pilih satu baris rekomendasi dulu");
        List<String> ids = solutions.get(row);
        cpuBox.setSelectedItem(inv.require(ids.get(0)));
        mbBox.setSelectedItem(inv.require(ids.get(1)));
        ramBox.setSelectedItem(inv.require(ids.get(2)));
        psuBox.setSelectedItem(inv.require(ids.get(3)));
        log.setText("Rakitan dipilih. Isi nama pelanggan lalu klik 'Reservasi Rakitan'.\n");
    }

    private void findSubstitute() {
        Component c = (Component) subBox.getSelectedItem();
        if (c == null) throw new InvalidInputException("Pilih komponen dulu");
        List<String> result = prolog.substitutes(c.getId());
        if (result.isEmpty()) {
            log.setText("Tidak ada pengganti bertingkat yang stoknya tersedia untuk " + c.getId() + ".\n");
            return;
        }
        StringBuilder sb = new StringBuilder("Pengganti " + c.getId() + " (stok > 0), urut dari pengganti langsung:\n");
        for (String id : result) {
            Component p = inv.require(id);
            sb.append(" - ").append(p.getId()).append(" ").append(p.getName())
              .append(" (stok ").append(p.getQtyAvailable()).append(")\n");
        }
        log.setText(sb.toString());
    }
}
