package sigma_pc.ui;

import java.awt.FlowLayout;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import sigma_pc.exception.AccessDeniedException;
import sigma_pc.exception.InsufficientStockException;
import sigma_pc.exception.InvalidInputException;
import sigma_pc.exception.PrologException;
import sigma_pc.model.Component;

/** Fungsi bantu kecil untuk semua panel. */
final class UiUtil {
    private UiUtil() {}

    static String rupiah(long value) {
        return "Rp " + String.format(Locale.US, "%,d", value).replace(',', '.');
    }

    /**
     * Menjalankan aksi pengguna. Kesalahan domain tidak membuat aplikasi berhenti:
     * hanya muncul peringatan lalu aplikasi tetap bisa dipakai (Kualitas 1).
     */
    static boolean run(java.awt.Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (InsufficientStockException | InvalidInputException | AccessDeniedException | PrologException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }

    static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setFillsViewportHeight(true);
        t.setRowHeight(22);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return t;
    }

    static JPanel row(java.awt.Component... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (java.awt.Component c : items) p.add(c);
        return p;
    }

    /** Menampilkan "C006 - Nama (stok 3)" di dalam combo box. */
    static class StockRenderer extends DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                               boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, focus);
            if (value instanceof Component) {
                Component c = (Component) value;
                setText(c.getId() + " - " + c.getName() + " (stok " + c.getQtyAvailable() + ")");
            }
            return this;
        }
    }
}
