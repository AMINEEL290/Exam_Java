package ma.reservation.service;

import ma.reservation.config.AppConfig;
import ma.reservation.dao.UtilisateurDAO;
import ma.reservation.model.Role;
import ma.reservation.model.Utilisateur;

import java.sql.SQLException;
import java.util.Optional;

public final class AuthService {
    private final UtilisateurDAO users;

    public AuthService(UtilisateurDAO users) {
        this.users = users;
    }

    public Optional<Utilisateur> authenticate(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        return users.authenticate(email.trim(), password);
    }

    public void bootstrapConfiguredAccounts() throws SQLException {
        createConfiguredAccount("admin.name", "admin.email", "admin.password", Role.ADMIN);
        createConfiguredAccount("user.name", "user.email", "user.password", Role.UTILISATEUR);
    }

    private void createConfiguredAccount(String nameKey, String emailKey, String passwordKey, Role role)
            throws SQLException {
        String email = AppConfig.get(emailKey, "");
        String password = AppConfig.get(passwordKey, "");
        String name = AppConfig.get(nameKey, "");
        if (email.isBlank() && password.isBlank() && name.isBlank()) {
            return;
        }
        if (email.isBlank() || password.length() < 12 || name.isBlank()) {
            throw new IllegalStateException("Configurez " + nameKey + ", " + emailKey
                    + " et " + passwordKey + " dans config.properties "
                    + "(mot de passe de 12 caractères minimum).");
        }
        if (!users.existsByEmail(email)) {
            users.create(name.trim(), email.trim(), password, role);
        }
    }
}
