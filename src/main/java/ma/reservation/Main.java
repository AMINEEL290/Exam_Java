package ma.reservation;

import ma.reservation.server.ServerMain;
import ma.reservation.ui.LoginFrame;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("server")) {
            ServerMain.main(new String[0]);
        } else {
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }
}
