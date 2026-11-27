package ma.reservation.network;

import java.io.Serializable;

public record RoomData(long id, String name, String type, int capacity, boolean available)
        implements Serializable {
    private static final long serialVersionUID = 1L;
}
