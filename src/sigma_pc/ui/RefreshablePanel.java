package sigma_pc.ui;

import javax.swing.JPanel;

/** Panel yang bisa memuat ulang datanya dari service (dipanggil saat tab dibuka). */
abstract class RefreshablePanel extends JPanel {
    abstract void refresh();
}
