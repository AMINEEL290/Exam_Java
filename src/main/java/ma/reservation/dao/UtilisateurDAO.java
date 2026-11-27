package ma.reservation.dao;

import ma.reservation.model.Role;
import ma.reservation.model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public final class UtilisateurDAO {
    public Optional<Utilisateur> authenticate(String email, String encodedPassword) throws SQLException {
        String sql = """
                SELECT id, nom, email, role, "motDePasse" FROM "Utilisateur"
                WHERE lower(email) = lower(?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                if (!PasswordHasher.verify(encodedPassword, result.getString("motDePasse"))) {
                    return Optional.empty();
                }
                return Optional.of(new Utilisateur(
                        result.getLong("id"),
                        result.getString("nom"),
                        result.getString("email"),
                        Role.valueOf(result.getString("role"))));
            }
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM \"Utilisateur\" WHERE lower(email) = lower(?)")) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public void create(String name, String email, String plainPassword, Role role) throws SQLException {
        String sql = """
                INSERT INTO "Utilisateur" (nom, email, "motDePasse", role)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, PasswordHasher.hash(plainPassword));
            statement.setString(4, role.name());
            statement.executeUpdate();
        }
    }
}
