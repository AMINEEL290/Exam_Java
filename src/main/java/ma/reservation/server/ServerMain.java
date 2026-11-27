package ma.reservation.server;

public final class ServerMain {
    private ServerMain() {
    }

    public static void main(String[] args) {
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
