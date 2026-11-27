package ma.reservation.service;

import ma.reservation.dao.SalleDAO;
import ma.reservation.model.Role;
import ma.reservation.model.Salle;
import ma.reservation.model.Utilisateur;

import java.sql.SQLException;
import java.util.List;

public final class SalleService {
    private final SalleDAO rooms;

    public SalleService(SalleDAO rooms) {
        this.rooms = rooms;
    }

    public List<Salle> list() throws SQLException {
        return rooms.findAll();
    }

    public long add(Utilisateur actor, Salle room) throws SQLException {
        requireAdmin(actor);
        validate(room);
        return rooms.create(room);
    }

    public void update(Utilisateur actor, Salle room) throws SQLException {
        requireAdmin(actor);
        validate(room);
        if (!rooms.update(room)) {
            throw new BusinessException("La salle à modifier est introuvable.");
        }
    }

    public void delete(Utilisateur actor, long roomId) throws SQLException {
        requireAdmin(actor);
        if (roomId <= 0 || !rooms.delete(roomId)) {
            throw new BusinessException("La salle à supprimer est introuvable ou encore référencée.");
        }
    }

    private static void validate(Salle room) {
        if (room == null || room.nom() == null || room.nom().isBlank()
                || room.type() == null || room.type().isBlank() || room.capacite() <= 0) {
            throw new BusinessException("Le nom, le type et une capacité positive sont obligatoires.");
        }
    }

    private static void requireAdmin(Utilisateur actor) {
        if (actor == null || actor.role() != Role.ADMIN) {
            throw new BusinessException("Cette opération est réservée aux administrateurs.");
        }
    }
}
