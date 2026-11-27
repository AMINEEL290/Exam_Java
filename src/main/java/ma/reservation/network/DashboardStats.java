package ma.reservation.network;

import java.io.Serializable;

public record DashboardStats(long roomCount, long reservationCount,
                             long confirmedCount, long cancelledCount) implements Serializable {
    private static final long serialVersionUID = 1L;
}
