package sigma_pc;

import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import sigma_pc.model.User;
import sigma_pc.prolog.PrologBridge;
import sigma_pc.service.AuthService;
import sigma_pc.service.InventoryService;
import sigma_pc.service.ReportService;
import sigma_pc.service.SeedData;
import sigma_pc.ui.LoginDialog;
import sigma_pc.ui.MainFrame;

/** Entry point: siapkan service -> dialog login -> jendela utama sesuai peran. */
public class Main {
    private static InventoryService inventory;
    private static AuthService auth;
    private static ReportService report;
    private static PrologBridge prolog;

    public static void main(String[] args) {
        inventory = new InventoryService(250000);
        auth = new AuthService();
        SeedData.load(inventory, auth);
        report = new ReportService(inventory);
        Path prologDir = Paths.get(System.getProperty("prolog.dir", "prolog"));
        prolog = new PrologBridge(prologDir, inventory, System.getProperty("swipl", "swipl"));

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            showLogin();
        });
    }

    private static void showLogin() {
        LoginDialog dialog = new LoginDialog(auth);
        dialog.setVisible(true);                 // modal: lanjut setelah dialog ditutup
        User user = dialog.getUser();
        if (user == null) System.exit(0);        // login dibatalkan
        new MainFrame(user, inventory, report, prolog, Main::showLogin).setVisible(true);
    }
}
