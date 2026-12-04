package sigma_pc.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import sigma_pc.model.User;
import sigma_pc.service.AuthService;

/** Dialog login. Setelah ditutup, getUser() berisi pengguna yang berhasil login atau null jika dibatalkan. */
public class LoginDialog extends JDialog {
    private User user;

    public LoginDialog(AuthService auth) {
        super((JFrame) null, "SIGAP-PC - Login", true);
        JTextField username = new JTextField(14);
        JPasswordField password = new JPasswordField(14);
        JButton login = new JButton("Masuk");

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
        form.add(new JLabel("Username"));
        form.add(username);
        form.add(new JLabel("Password"));
        form.add(password);

        JLabel hint = new JLabel("<html><small>Contoh: admin / admin123, teknisi / teknisi123</small></html>");
        hint.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));

        login.addActionListener(e -> {
            boolean ok = UiUtil.run(this, () -> user = auth.login(username.getText(), new String(password.getPassword())));
            if (ok) dispose();
        });
        getRootPane().setDefaultButton(login);

        add(form, BorderLayout.NORTH);
        add(hint, BorderLayout.CENTER);
        add(UiUtil.row(login), BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    public User getUser() {
        return user;
    }
}
