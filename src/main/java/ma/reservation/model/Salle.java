package ma.reservation.model;

import java.io.Serializable;

public record Salle(long id, String nom, String type, int capacite, boolean disponible)
        implements Serializable {
    private static final long serialVersionUID = 1L;
}
