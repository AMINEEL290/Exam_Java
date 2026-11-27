package ma.reservation.network;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservationData(
        long reservationId,
        long roomId,
        LocalDate date,
        LocalTime start,
        LocalTime end,
        String motive) implements Serializable {
    private static final long serialVersionUID = 1L;
}
