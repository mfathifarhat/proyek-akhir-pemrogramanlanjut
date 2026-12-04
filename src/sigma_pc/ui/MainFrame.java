package sigma_pc.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import sigma_pc.model.User;
import sigma_pc.prolog.PrologBridge;
import sigma_pc.service.InventoryService;
import sigma_pc.service.ReportService;

/** Jendela utama. Tab yang tampil ditentukan oleh user.getMenu() sehingga mengikuti peran. */
public class MainFrame extends JFrame {
    private final List<RefreshablePanel> panels = new ArrayList<>();

    public MainFrame(User user, InventoryService inv, ReportService report, PrologBridge prolog, Runnable onLogout) {
        super("SIGAP-PC - " + user.getRole());
        JTabbedPane tabs = new JTabbedPane();
        for (String name : user.getMenu()) {
            RefreshablePanel panel = createPanel(name, user, inv, report, prolog);
            panels.add(panel);
            tabs.addTab(name, panel);
        }
        tabs.addChangeListener(e -> panels.get(tabs.getSelectedIndex()).refresh());

        JButton logout = new JButton("Keluar");
        logout.addActionListener(e -> { dispose(); onLogout.run(); });
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        header.add(new JLabel("Login sebagai: " + user.getDisplayName() + " (" + user.getRole() + ")"), BorderLayout.WEST);
        header.add(logout, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        setSize(1000, 680);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private RefreshablePanel createPanel(String name, User user, InventoryService inv, ReportService report, PrologBridge prolog) {
        switch (name) {
            case User.TAB_INVENTORY: return new InventoryPanel(user, inv);
            case User.TAB_ASSEMBLY: return new AssemblyPanel(inv, prolog);
            case User.TAB_RESERVATION: return new ReservationPanel(inv);
            case User.TAB_REPORT: return new ReportPanel(report);
            default: throw new IllegalArgumentException("Tab tidak dikenal: " + name);
        }
    }
}
