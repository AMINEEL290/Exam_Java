package ma.reservation.network;

import java.io.Serializable;

public record IdData(long id) implements Serializable {
    private static final long serialVersionUID = 1L;
}
