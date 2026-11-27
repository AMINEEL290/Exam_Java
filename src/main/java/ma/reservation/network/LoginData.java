package ma.reservation.network;

import java.io.Serializable;

public record LoginData(String email, String password) implements Serializable {
    private static final long serialVersionUID = 1L;
}
