package ma.reservation.service;

import ma.reservation.dao.ReservationDAO;
import ma.reservation.model.Reservation;
import ma.reservation.model.Role;
import ma.reservation.model.StatutReservation;
import ma.reservation.model.Utilisateur;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ReservationService {
    private final ReservationDAO reservations;

    public ReservationService(ReservationDAO reservations) {
        this.reservations = reservations;
    }

    public long create(Utilisateur actor, long roomId, LocalDate date, LocalTime start,
                       LocalTime end, String motive) throws SQLException {
        requireAuthenticated(actor);
        validate(roomId, date, start, end, motive);
        return reservations.create(new Reservation(0, actor.id(), actor.nom(), roomId, "",
                date, start, end, motive.trim(), StatutReservation.CONFIRMEE));
    }

    public void update(Utilisateur actor, long reservationId, long roomId, LocalDate date,
                       LocalTime start, LocalTime end, String motive) throws SQLException {
        requireAuthenticated(actor);
        validate(roomId, date, start, end, motive);
        Reservation current = reservations.findById(reservationId)
                .orElseThrow(() -> new BusinessException("La réservation à modifier est introuvable."));
        requireOwnerOrAdmin(actor, current);
        if (current.statut() != StatutReservation.CONFIRMEE) {
            throw new BusinessException("Une réservation annulée ne peut pas être modifiée.");
        }
        reservations.update(new Reservation(current.id(), current.idUtilisateur(), current.nomUtilisateur(),
                roomId, "", date, start, end, motive.trim(), current.statut()));
    }

    public void cancel(Utilisateur actor, long reservationId) throws SQLException {
        requireAuthenticated(actor);
        Reservation current = reservations.findById(reservationId)
                .orElseThrow(() -> new BusinessException("La réservation est introuvable."));
        requireOwnerOrAdmin(actor, current);
        if (!reservations.cancel(reservationId)) {
            throw new BusinessException("La réservation est déjà annulée.");
        }
    }

    public List<Reservation> list(Utilisateur actor) throws SQLException {
        requireAuthenticated(actor);
        return actor.role() == Role.ADMIN
                ? reservations.findAll()
                : reservations.findByUser(actor.id());
    }

    public long count() throws SQLException {
        return reservations.count();
    }

    private static void validate(long roomId, LocalDate date, LocalTime start, LocalTime end, String motive) {
        if (roomId <= 0 || date == null || start == null || end == null || !end.isAfter(start)
                || motive == null || motive.isBlank() || motive.length() > 500) {
            throw new BusinessException("Vérifiez la salle, la date, les heures et le motif (500 caractères max).");
        }
    }

    private static void requireAuthenticated(Utilisateur actor) {
        if (actor == null) {
            throw new BusinessException("Authentification requise.");
        }
    }

    private static void requireOwnerOrAdmin(Utilisateur actor, Reservation reservation) {
        if (actor.role() != Role.ADMIN && actor.id() != reservation.idUtilisateur()) {
            throw new BusinessException("Vous ne pouvez gérer que vos propres réservations.");
        }
    }
}
