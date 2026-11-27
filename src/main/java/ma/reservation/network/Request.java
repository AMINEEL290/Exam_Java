package ma.reservation.network;

import java.io.Serializable;
import java.util.UUID;

public record Request(String requestId, Action action, Serializable payload) implements Serializable {
    private static final long serialVersionUID = 1L;

    public Request(Action action, Serializable payload) {
        this(UUID.randomUUID().toString(), action, payload);
    }
}
