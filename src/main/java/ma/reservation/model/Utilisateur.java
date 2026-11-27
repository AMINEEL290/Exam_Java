package ma.reservation.model;

import java.io.Serializable;

public record Utilisateur(long id, String nom, String email, Role role) implements Serializable {
    private static final long serialVersionUID = 1L;
}
