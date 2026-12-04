package sigma_pc.ui;

import java.awt.BorderLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import sigma_pc.exception.InvalidInputException;
import sigma_pc.model.AssemblyOrder;
import sigma_pc.model.Component;
import sigma_pc.service.Input;
import sigma_pc.service.InventoryService;

/** J2: reservasi stok per komponen dan penyelesaian/pembatalan pesanan. */
class ReservationPanel extends RefreshablePanel {
    private final InventoryService inv;
    private final JComboBox<Component> componentBox = new JComboBox<>();
    private final JTextField customer = new JTextField(12);
    private final JTextField qty = new JTextField("1", 4);
    private final DefaultTableModel model = UiUtil.readOnlyModel("ID", "Pelanggan", "Isi", "Total", "Margin", "Status");
    private final JTable table = UiUtil.table(model);

    ReservationPanel(InventoryService inv) {
        this.inv = inv;
        setLayout(new BorderLayout(6, 6));
        componentBox.setRenderer(new UiUtil.StockRenderer());

        JButton reserve = new JButton("Reservasi");
        reserve.addActionListener(e -> UiUtil.run(this, this::reserve));
        JPanel form = UiUtil.row(new JLabel("Pelanggan"), customer, new JLabel("Komponen"), componentBox,
                new JLabel("Jumlah"), qty, reserve);
        form.setBorder(BorderFactory.createTitledBorder("Reservasi stok baru"));

        JButton complete = new JButton("Selesaikan (jual)");
        JButton cancel = new JButton("Batalkan");
        complete.addActionListener(e -> UiUtil.run(this, () -> { inv.completeOrder(selectedOrderId()); refresh(); }));
        cancel.addActionListener(e -> UiUtil.run(this, () -> { inv.cancelOrder(selectedOrderId()); refresh(); }));

        add(form, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(complete, cancel), BorderLayout.SOUTH);
        refresh();
    }

    @Override
    void refresh() {
        Object selected = componentBox.getSelectedItem();
        componentBox.removeAllItems();
        for (Component c : inv.getComponents()) componentBox.addItem(c);
        if (selected != null) componentBox.setSelectedItem(selected);

        model.setRowCount(0);
        for (AssemblyOrder o : inv.getOrders()) {
            model.addRow(new Object[]{o.getId(), o.getCustomer(), o.summary(), UiUtil.rupiah(o.totalSell()),
                    UiUtil.rupiah(o.margin()), o.getStatus()});
        }
    }

    private void reserve() {
        Component c = (Component) componentBox.getSelectedItem();
        if (c == null) throw new InvalidInputException("Pilih komponen dulu");
        Map<String, Integer> lines = new LinkedHashMap<>();
        lines.put(c.getId(), Input.parseInt(qty.getText(), "Jumlah"));
        AssemblyOrder order = inv.reserveOrder(customer.getText(), lines);
        JOptionPane.showMessageDialog(this, "Reservasi " + order.getId() + " dibuat untuk " + order.getCustomer() + ".");
        refresh();
    }

    private String selectedOrderId() {
        int row = table.getSelectedRow();
        if (row < 0) throw new InvalidInputException("Pilih satu pesanan dulu");
        return (String) model.getValueAt(row, 0);
    }
}
