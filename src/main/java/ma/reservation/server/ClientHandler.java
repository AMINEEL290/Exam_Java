package ma.reservation.server;

import ma.reservation.client.SerializationFilters;
import ma.reservation.model.Reservation;
import ma.reservation.model.Salle;
import ma.reservation.model.StatutReservation;
import ma.reservation.model.Utilisateur;
import ma.reservation.network.Action;
import ma.reservation.network.DashboardStats;
import ma.reservation.network.IdData;
import ma.reservation.network.LoginData;
import ma.reservation.network.Request;
import ma.reservation.network.ReservationData;
import ma.reservation.network.Response;
import ma.reservation.network.RoomData;
import ma.reservation.service.AuthService;
import ma.reservation.service.BusinessException;
import ma.reservation.service.ReservationService;
import ma.reservation.service.SalleService;
import ma.reservation.util.FileLogger;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;
import java.util.ArrayList;

public final class ClientHandler implements Runnable {
    private final Socket socket;
    private final AuthService auth;
    private final ReservationService reservations;
    private final SalleService rooms;
    private Utilisateur user;

    public ClientHandler(Socket socket, AuthService auth, ReservationService reservations, SalleService rooms) {
        this.socket = socket;
        this.auth = auth;
        this.reservations = reservations;
        this.rooms = rooms;
    }

    @Override
    public void run() {
        String identity = "ANONYME";
        try {
            socket.setSoTimeout(30_000);
        } catch (IOException ex) {
            FileLogger.log(identity, "CLIENT_SOCKET_SETUP", false);
            return;
        }
        try (Socket client = socket;
             ObjectOutputStream output = new ObjectOutputStream(client.getOutputStream());
             ObjectInputStream input = new ObjectInputStream(client.getInputStream())) {
            output.flush();
            input.setObjectInputFilter(SerializationFilters.create());
            while (!client.isClosed()) {
                Object incoming;
                try {
                    incoming = input.readObject();
                } catch (EOFException ex) {
                    break;
                }
                if (!(incoming instanceof Request request)) {
                    break;
                }
                Response response;
                try {
                    response = handle(request);
                    if (user != null) {
                        identity = user.email();
                    }
                    FileLogger.log(identity, request.action().name(), response.success());
                } catch (BusinessException ex) {
                    response = Response.failure(request, ex.getMessage());
                    FileLogger.log(identity, request.action().name(), false);
                } catch (SQLException ex) {
                    System.err.println("Erreur JDBC (" + request.action() + ") : " + ex.getMessage());
                    response = Response.failure(request, "Erreur de base de données. Réessayez plus tard.");
                    FileLogger.log(identity, request.action().name(), false);
                } catch (RuntimeException ex) {
                    System.err.println("Erreur serveur (" + request.action() + ") : " + ex.getMessage());
                    response = Response.failure(request, "Une erreur interne est survenue.");
                    FileLogger.log(identity, request.action().name(), false);
                }
                output.writeObject(response);
                output.flush();
                output.reset();
            }
        } catch (IOException | ClassNotFoundException ex) {
            FileLogger.log(identity, "CLIENT_DISCONNECTED", false);
        }
    }

    private Response handle(Request request) throws SQLException {
        if (request.action() == null) {
            throw new BusinessException("Action inconnue.");
        }
        if (request.action() == Action.LOGIN) {
            if (!(request.payload() instanceof LoginData login)) {
                throw new BusinessException("Données de connexion invalides.");
            }
            user = auth.authenticate(login.email(), login.password()).orElse(null);
            if (user == null) {
                return Response.failure(request, "Adresse e-mail ou mot de passe incorrect.");
            }
            return Response.success(request, "Connexion réussie.", user);
        }
        if (user == null) {
            throw new BusinessException("Veuillez vous connecter avant de continuer.");
        }
        return switch (request.action()) {
            case LIST_ROOMS -> Response.success(request, "Salles chargées.", new ArrayList<>(rooms.list()));
            case LIST_RESERVATIONS -> Response.success(
                    request, "Réservations chargées.", new ArrayList<>(reservations.list(user)));
            case CREATE_RESERVATION -> {
                ReservationData data = payload(request, ReservationData.class);
                long id = reservations.create(user, data.roomId(), data.date(), data.start(), data.end(), data.motive());
                yield Response.success(request, "Réservation créée (n° " + id + ").", new IdData(id));
            }
            case UPDATE_RESERVATION -> {
                ReservationData data = payload(request, ReservationData.class);
                reservations.update(user, data.reservationId(), data.roomId(), data.date(),
                        data.start(), data.end(), data.motive());
                yield Response.success(request, "Réservation modifiée.", null);
            }
            case CANCEL_RESERVATION -> {
                reservations.cancel(user, payload(request, IdData.class).id());
                yield Response.success(request, "Réservation annulée.", null);
            }
            case ADD_ROOM -> {
                long id = rooms.add(user, asRoom(payload(request, RoomData.class)));
                yield Response.success(request, "Salle créée (n° " + id + ").", new IdData(id));
            }
            case UPDATE_ROOM -> {
                rooms.update(user, asRoom(payload(request, RoomData.class)));
                yield Response.success(request, "Salle modifiée.", null);
            }
            case DELETE_ROOM -> {
                rooms.delete(user, payload(request, IdData.class).id());
                yield Response.success(request, "Salle supprimée.", null);
            }
            case DASHBOARD_STATS -> {
                long roomCount = rooms.list().size();
                var all = reservations.list(user);
                long confirmed = all.stream()
                        .filter(r -> r.statut() == StatutReservation.CONFIRMEE).count();
                long cancelled = all.size() - confirmed;
                yield Response.success(request, "Statistiques chargées.",
                        new DashboardStats(roomCount, all.size(), confirmed, cancelled));
            }
            case LOGIN -> throw new IllegalStateException("LOGIN traité séparément.");
        };
    }

    private static <T> T payload(Request request, Class<T> type) {
        if (!type.isInstance(request.payload())) {
            throw new BusinessException("Données de requête invalides.");
        }
        return type.cast(request.payload());
    }

    private static Salle asRoom(RoomData data) {
        return new Salle(data.id(), data.name(), data.type(), data.capacity(), data.available());
    }
}
