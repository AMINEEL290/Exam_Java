package ma.reservation.dao;

import ma.reservation.model.Salle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SalleDAO {
    public List<Salle> findAll() throws SQLException {
        String sql = "SELECT id, nom, type, capacite, disponible FROM \"Salle\" ORDER BY nom";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Salle> rooms = new ArrayList<>();
            while (result.next()) {
                rooms.add(map(result));
            }
            return rooms;
        }
    }

    public Optional<Salle> findById(long id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, nom, type, capacite, disponible FROM \"Salle\" WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    public long create(Salle room) throws SQLException {
        String sql = """
                INSERT INTO "Salle" (nom, type, capacite, disponible) VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, room);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La création de la salle n'a retourné aucun identifiant.");
                }
                return keys.getLong(1);
            }
        }
    }

    public boolean update(Salle room) throws SQLException {
        String sql = """
                UPDATE "Salle" SET nom = ?, type = ?, capacite = ?, disponible = ? WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, room);
            statement.setLong(5, room.id());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(long id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM \"Salle\" WHERE id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private static void bind(PreparedStatement statement, Salle room) throws SQLException {
        statement.setString(1, room.nom());
        statement.setString(2, room.type());
        statement.setInt(3, room.capacite());
        statement.setBoolean(4, room.disponible());
    }

    private static Salle map(ResultSet result) throws SQLException {
        return new Salle(result.getLong("id"), result.getString("nom"), result.getString("type"),
                result.getInt("capacite"), result.getBoolean("disponible"));
    }
}
