package ma.reservation.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

public record Reservation(
        long id,
        long idUtilisateur,
        String nomUtilisateur,
        long idSalle,
        String nomSalle,
        LocalDate date,
        LocalTime heureDebut,
        LocalTime heureFin,
        String motif,
        StatutReservation statut) implements Serializable {
    private static final long serialVersionUID = 1L;
}
