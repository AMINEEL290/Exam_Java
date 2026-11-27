package ma.reservation.dao;

import ma.reservation.model.Reservation;
import ma.reservation.model.StatutReservation;
import ma.reservation.service.BusinessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ReservationDAO {
    public long create(Reservation reservation) throws SQLException {
        return saveInTransaction(reservation, false);
    }

    public boolean update(Reservation reservation) throws SQLException {
        return saveInTransaction(reservation, true) > 0;
    }

    private long saveInTransaction(Reservation reservation, boolean update) throws SQLException {
        String lockSql = "SELECT disponible FROM \"Salle\" WHERE id = ? FOR UPDATE";
        String conflictSql = """
                SELECT 1 FROM "Reservation"
                WHERE "idSalle" = ? AND "date" = ? AND statut = 'CONFIRMEE'
                  AND "heureDebut" < ? AND "heureFin" > ?
                  AND (? = 0 OR id <> ?)
                LIMIT 1
                """;
        String writeSql = update
                ? """
                  UPDATE "Reservation"
                  SET "idSalle" = ?, "date" = ?, "heureDebut" = ?, "heureFin" = ?, motif = ?
                  WHERE id = ? AND statut = 'CONFIRMEE'
                  """
                : """
                  INSERT INTO "Reservation"
                      ("idUtilisateur", "idSalle", "date", "heureDebut", "heureFin", motif, statut)
                  VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMEE')
                  """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement(lockSql)) {
                    lock.setLong(1, reservation.idSalle());
                    try (ResultSet room = lock.executeQuery()) {
                        if (!room.next()) {
                            throw new BusinessException("La salle sélectionnée n'existe pas.");
                        }
                        if (!room.getBoolean("disponible")) {
                            throw new BusinessException("Cette salle n'est pas réservable.");
                        }
                    }
                }

                try (PreparedStatement conflict = connection.prepareStatement(conflictSql)) {
                    conflict.setLong(1, reservation.idSalle());
                    conflict.setObject(2, reservation.date());
                    conflict.setObject(3, reservation.heureFin());
                    conflict.setObject(4, reservation.heureDebut());
                    conflict.setLong(5, update ? reservation.id() : 0);
                    conflict.setLong(6, update ? reservation.id() : 0);
                    try (ResultSet result = conflict.executeQuery()) {
                        if (result.next()) {
                            throw new BusinessException("La salle est indisponible sur ce créneau.");
                        }
                    }
                }

                long resultId;
                try (PreparedStatement write = connection.prepareStatement(
                        writeSql, update ? Statement.NO_GENERATED_KEYS : Statement.RETURN_GENERATED_KEYS)) {
                    if (update) {
                        write.setLong(1, reservation.idSalle());
                        write.setObject(2, reservation.date());
                        write.setObject(3, reservation.heureDebut());
                        write.setObject(4, reservation.heureFin());
                        write.setString(5, reservation.motif());
                        write.setLong(6, reservation.id());
                        if (write.executeUpdate() != 1) {
                            throw new BusinessException("La réservation à modifier est introuvable.");
                        }
                        resultId = reservation.id();
                    } else {
                        write.setLong(1, reservation.idUtilisateur());
                        write.setLong(2, reservation.idSalle());
                        write.setObject(3, reservation.date());
                        write.setObject(4, reservation.heureDebut());
                        write.setObject(5, reservation.heureFin());
                        write.setString(6, reservation.motif());
                        write.executeUpdate();
                        try (ResultSet keys = write.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("La réservation créée n'a retourné aucun identifiant.");
                            }
                            resultId = keys.getLong(1);
                        }
                    }
                }
                connection.commit();
                return resultId;
            } catch (SQLException | RuntimeException ex) {
                rollback(connection, ex);
                if (ex instanceof SQLException sqlException && "23P01".equals(sqlException.getSQLState())) {
                    throw new BusinessException("La salle est indisponible sur ce créneau.");
                }
                throw ex;
            }
        }
    }

    public List<Reservation> findAll() throws SQLException {
        return queryReservations("""
                SELECT r.id, r."idUtilisateur", u.nom AS nom_utilisateur,
                       r."idSalle", s.nom AS nom_salle, r."date", r."heureDebut",
                       r."heureFin", r.motif, r.statut
                FROM "Reservation" r
                JOIN "Utilisateur" u ON u.id = r."idUtilisateur"
                JOIN "Salle" s ON s.id = r."idSalle"
                ORDER BY r."date" DESC, r."heureDebut"
                """, null);
    }

    public List<Reservation> findByUser(long userId) throws SQLException {
        return queryReservations("""
                SELECT r.id, r."idUtilisateur", u.nom AS nom_utilisateur,
                       r."idSalle", s.nom AS nom_salle, r."date", r."heureDebut",
                       r."heureFin", r.motif, r.statut
                FROM "Reservation" r
                JOIN "Utilisateur" u ON u.id = r."idUtilisateur"
                JOIN "Salle" s ON s.id = r."idSalle"
                WHERE r."idUtilisateur" = ?
                ORDER BY r."date" DESC, r."heureDebut"
                """, userId);
    }

    public Optional<Reservation> findById(long id) throws SQLException {
        String sql = """
                SELECT r.id, r."idUtilisateur", u.nom AS nom_utilisateur,
                       r."idSalle", s.nom AS nom_salle, r."date", r."heureDebut",
                       r."heureFin", r.motif, r.statut
                FROM "Reservation" r
                JOIN "Utilisateur" u ON u.id = r."idUtilisateur"
                JOIN "Salle" s ON s.id = r."idSalle"
                WHERE r.id = ?
                """;
        List<Reservation> found = queryReservations(sql, id);
        return found.stream().findFirst();
    }

    public boolean cancel(long id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE \"Reservation\" SET statut = 'ANNULEE' WHERE id = ? AND statut = 'CONFIRMEE'")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    public long count() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT count(*) FROM \"Reservation\"");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    private List<Reservation> queryReservations(String sql, Long parameter) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (parameter != null) {
                statement.setLong(1, parameter);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<Reservation> reservations = new ArrayList<>();
                while (result.next()) {
                    reservations.add(map(result));
                }
                return reservations;
            }
        }
    }

    private static Reservation map(ResultSet result) throws SQLException {
        return new Reservation(
                result.getLong("id"),
                result.getLong("idUtilisateur"),
                result.getString("nom_utilisateur"),
                result.getLong("idSalle"),
                result.getString("nom_salle"),
                result.getObject("date", LocalDate.class),
                result.getObject("heureDebut", LocalTime.class),
                result.getObject("heureFin", LocalTime.class),
                result.getString("motif"),
                StatutReservation.valueOf(result.getString("statut")));
    }

    private static void rollback(Connection connection, Throwable original) throws SQLException {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }
}
