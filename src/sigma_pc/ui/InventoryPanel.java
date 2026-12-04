package sigma_pc.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import sigma_pc.model.Component;
import sigma_pc.model.User;
import sigma_pc.service.ComponentFactory;
import sigma_pc.service.InventoryService;
import sigma_pc.service.Input;

/** J1 + J2: CRUD komponen dan stok masuk/keluar. Admin melihat harga beli dan margin; Teknisi hanya melihat. */
class InventoryPanel extends RefreshablePanel {
    private final User user;
    private final InventoryService inv;
    private final boolean admin;
    private final DefaultTableModel model;
    private final JTable table;

    InventoryPanel(User user, InventoryService inv) {
        this.user = user;
        this.inv = inv;
        this.admin = user.canEditBuyPrice();
        setLayout(new BorderLayout());

        model = admin
                ? UiUtil.readOnlyModel("ID", "Kategori", "Nama", "Spesifikasi", "Harga Beli", "Harga Jual", "Margin", "Tersedia", "Direservasi", "Terjual", "Min")
                : UiUtil.readOnlyModel("ID", "Kategori", "Nama", "Spesifikasi", "Harga Jual", "Tersedia", "Direservasi");
        table = UiUtil.table(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton stockOut = new JButton("Stok Keluar");
        stockOut.addActionListener(e -> stockOut());
        JPanel buttons = UiUtil.row();
        if (admin) {
            JButton add = new JButton("Tambah");
            JButton edit = new JButton("Ubah");
            JButton del = new JButton("Hapus");
            JButton stockIn = new JButton("Stok Masuk");
            JButton sub = new JButton("Atur Pengganti");
            add.addActionListener(e -> addComponent());
            edit.addActionListener(e -> editComponent());
            del.addActionListener(e -> deleteComponent());
            stockIn.addActionListener(e -> stockIn());
            sub.addActionListener(e -> addSubstitute());
            for (JButton b : new JButton[]{add, edit, del, stockIn, stockOut, sub}) buttons.add(b);
        } else {
            buttons.add(stockOut);
            buttons.add(new JLabel("Mode lihat saja: harga beli tidak ditampilkan."));
        }
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    void refresh() {
        model.setRowCount(0);
        for (Component c : inv.getComponents()) {
            if (admin) {
                model.addRow(new Object[]{c.getId(), c.getCategory(), c.getName(), c.getSpecSummary(),
                        UiUtil.rupiah(c.getBuyPrice()), UiUtil.rupiah(c.getSellPrice()), UiUtil.rupiah(c.margin()),
                        c.getQtyAvailable(), c.getQtyReserved(), c.getQtySold(), c.getMinStock()});
            } else {
                model.addRow(new Object[]{c.getId(), c.getCategory(), c.getName(), c.getSpecSummary(),
                        UiUtil.rupiah(c.getSellPrice()), c.getQtyAvailable(), c.getQtyReserved()});
            }
        }
    }

    private String selectedId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih satu baris komponen dulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return (String) model.getValueAt(row, 0);
    }

    private void addComponent() {
        JComboBox<String> category = new JComboBox<>(new String[]{Component.CPU, Component.MOTHERBOARD, Component.RAM, Component.PSU});
        JTextField id = new JTextField(), name = new JTextField(), buy = new JTextField(), sell = new JTextField(),
                qty = new JTextField("0"), min = new JTextField("2"), s1 = new JTextField(), s2 = new JTextField(), s3 = new JTextField();
        JLabel l1 = new JLabel(), l2 = new JLabel(), l3 = new JLabel();
        Runnable updateLabels = () -> {
            String cat = (String) category.getSelectedItem();
            String[] labels = specLabels(cat);
            l1.setText(labels[0]); l2.setText(labels[1]); l3.setText(labels[2]);
        };
        category.addActionListener(e -> updateLabels.run());
        updateLabels.run();

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Kategori")); form.add(category);
        form.add(new JLabel("ID (mis. C008)")); form.add(id);
        form.add(new JLabel("Nama")); form.add(name);
        form.add(new JLabel("Harga beli")); form.add(buy);
        form.add(new JLabel("Harga jual")); form.add(sell);
        form.add(new JLabel("Stok awal")); form.add(qty);
        form.add(new JLabel("Stok minimum")); form.add(min);
        form.add(l1); form.add(s1);
        form.add(l2); form.add(s2);
        form.add(l3); form.add(s3);

        if (JOptionPane.showConfirmDialog(this, form, "Tambah Komponen", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        UiUtil.run(this, () -> {
            Component c = ComponentFactory.create((String) category.getSelectedItem(), id.getText(), name.getText(),
                    Input.parseLong(buy.getText(), "Harga beli"), Input.parseLong(sell.getText(), "Harga jual"),
                    Input.parseInt(qty.getText(), "Stok awal"), Input.parseInt(min.getText(), "Stok minimum"),
                    s1.getText(), s2.getText(), s3.getText());
            inv.addComponent(user, c);
            refresh();
        });
    }

    private static String[] specLabels(String category) {
        switch (category) {
            case Component.CPU: return new String[]{"Socket", "TDP (Watt)", "RAM didukung (pisah koma)"};
            case Component.MOTHERBOARD: return new String[]{"Socket", "Tipe RAM", "(tidak dipakai)"};
            case Component.RAM: return new String[]{"Tipe RAM", "Kapasitas (GB)", "Kecepatan (MHz)"};
            default: return new String[]{"Daya (Watt)", "(tidak dipakai)", "(tidak dipakai)"};
        }
    }

    private void editComponent() {
        String id = selectedId();
        if (id == null) return;
        Component c = inv.require(id);
        JTextField name = new JTextField(c.getName()), buy = new JTextField(String.valueOf(c.getBuyPrice())),
                sell = new JTextField(String.valueOf(c.getSellPrice())), min = new JTextField(String.valueOf(c.getMinStock()));
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nama")); form.add(name);
        form.add(new JLabel("Harga beli")); form.add(buy);
        form.add(new JLabel("Harga jual")); form.add(sell);
        form.add(new JLabel("Stok minimum")); form.add(min);
        if (JOptionPane.showConfirmDialog(this, form, "Ubah " + id, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        UiUtil.run(this, () -> {
            inv.updateComponent(user, id, name.getText(), Input.parseLong(buy.getText(), "Harga beli"),
                    Input.parseLong(sell.getText(), "Harga jual"), Input.parseInt(min.getText(), "Stok minimum"));
            refresh();
        });
    }

    private void deleteComponent() {
        String id = selectedId();
        if (id == null) return;
        if (JOptionPane.showConfirmDialog(this, "Hapus komponen " + id + "?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        UiUtil.run(this, () -> { inv.removeComponent(user, id); refresh(); });
    }

    private void stockIn() {
        String id = selectedId();
        if (id == null) return;
        String text = JOptionPane.showInputDialog(this, "Jumlah stok masuk untuk " + id + ":");
        if (text == null) return;
        UiUtil.run(this, () -> { inv.stockIn(user, id, Input.parseInt(text, "Jumlah")); refresh(); });
    }

    private void stockOut() {
        String id = selectedId();
        if (id == null) return;
        String text = JOptionPane.showInputDialog(this, "Jumlah stok keluar (jual langsung) untuk " + id + ":");
        if (text == null) return;
        UiUtil.run(this, () -> { inv.stockOut(id, Input.parseInt(text, "Jumlah")); refresh(); });
    }

    private void addSubstitute() {
        String id = selectedId();
        if (id == null) return;
        String to = JOptionPane.showInputDialog(this, id + " dapat digantikan oleh komponen (isi ID, mis. C006):");
        if (to == null) return;
        UiUtil.run(this, () -> {
            inv.addSubstitute(user, id, to);
            JOptionPane.showMessageDialog(this, id + " -> " + to.trim().toUpperCase() + " tersimpan sebagai relasi pengganti.");
        });
    }
}
