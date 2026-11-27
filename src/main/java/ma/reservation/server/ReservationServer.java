package ma.reservation.server;

import ma.reservation.dao.ReservationDAO;
import ma.reservation.dao.SalleDAO;
import ma.reservation.dao.UtilisateurDAO;
import ma.reservation.service.AuthService;
import ma.reservation.service.ReservationService;
import ma.reservation.service.SalleService;
import ma.reservation.util.FileLogger;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ReservationServer implements AutoCloseable {
    public static final int PORT = 5000;
    private final ExecutorService clients = Executors.newCachedThreadPool();
    private final AuthService auth = new AuthService(new UtilisateurDAO());
    private final ReservationService reservationService = new ReservationService(new ReservationDAO());
    private final SalleService roomService = new SalleService(new SalleDAO());
    private volatile boolean running;
    private ServerSocket serverSocket;

    public void start() throws IOException {
        try {
            auth.bootstrapConfiguredAccounts();
        } catch (Exception ex) {
            throw new IOException("Impossible d'initialiser les comptes configurés : " + ex.getMessage(), ex);
        }
        serverSocket = new ServerSocket(PORT);
        running = true;
        System.out.println("Serveur de réservations à l'écoute sur le port " + PORT);
        FileLogger.log("SYSTEME", "SERVER_START", true);
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                clients.execute(new ClientHandler(socket, auth, reservationService, roomService));
            } catch (IOException ex) {
                if (running) {
                    FileLogger.log("SYSTEME", "CLIENT_ACCEPT_FAILURE", false);
                    throw ex;
                }
            }
        }
    }

    @Override
    public void close() throws IOException {
        running = false;
        if (serverSocket != null) {
            serverSocket.close();
        }
        clients.shutdownNow();
        FileLogger.log("SYSTEME", "SERVER_STOP", true);
    }
}
