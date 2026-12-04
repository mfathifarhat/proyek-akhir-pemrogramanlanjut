package sigma_pc.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import sigma_pc.model.Component;
import sigma_pc.service.ReportService;

/** J4: laporan margin, stok kritis, dan estimasi biaya restock. */
class ReportPanel extends RefreshablePanel {
    private final ReportService report;
    private final DefaultTableModel marginModel = UiUtil.readOnlyModel("ID", "Nama", "Kategori", "Margin / unit");
    private final DefaultTableModel lowModel = UiUtil.readOnlyModel("ID", "Nama", "Tersedia", "Min", "Beli (unit)", "Estimasi biaya");
    private final JLabel summary = new JLabel();

    ReportPanel(ReportService report) {
        this.report = report;
        setLayout(new BorderLayout(6, 6));

        JPanel tables = new JPanel(new GridLayout(2, 1, 6, 6));
        JScrollPane margin = new JScrollPane(UiUtil.table(marginModel));
        margin.setBorder(BorderFactory.createTitledBorder("Komponen diurutkan dari margin tertinggi"));
        JScrollPane low = new JScrollPane(UiUtil.table(lowModel));
        low.setBorder(BorderFactory.createTitledBorder("Restock alert (stok tersedia <= stok minimum)"));
        tables.add(margin);
        tables.add(low);

        JButton reload = new JButton("Muat ulang");
        reload.addActionListener(e -> refresh());
        add(tables, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.add(summary, BorderLayout.CENTER);
        south.add(UiUtil.row(reload), BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    void refresh() {
        marginModel.setRowCount(0);
        for (Component c : report.sortByMargin()) {
            marginModel.addRow(new Object[]{c.getId(), c.getName(), c.getCategory(), UiUtil.rupiah(c.margin())});
        }
        lowModel.setRowCount(0);
        for (Component c : report.lowStock()) {
            lowModel.addRow(new Object[]{c.getId(), c.getName(), c.getQtyAvailable(), c.getMinStock(),
                    report.restockQty(c), UiUtil.rupiah(report.restockCost(c))});
        }
        summary.setText("<html>Total estimasi restock: <b>" + UiUtil.rupiah(report.totalRestockCost())
                + "</b> | Margin pesanan selesai: <b>" + UiUtil.rupiah(report.completedOrderMargin())
                + "</b> | Stok per kategori: " + report.stockByCategory() + "</html>");
    }
}
