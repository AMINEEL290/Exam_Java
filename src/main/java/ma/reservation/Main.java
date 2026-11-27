package ma.reservation;

import ma.reservation.server.ReservationServer;
import ma.reservation.ui.LoginFrame;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("server")) {
            runServer();
        } else {
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }

    private static void runServer() {
        ReservationServer server = new ReservationServer();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                server.close();
            } catch (Exception ex) {
                System.err.println("Erreur lors de l'arrêt du serveur : " + ex.getMessage());
            }
        }));
        try {
            server.start();
        } catch (Exception ex) {
            System.err.println("Impossible de démarrer le serveur : " + ex.getMessage());
            System.exit(1);
        }
    }
}
