package ma.reservation.network;

import java.io.Serializable;

public record Response(String requestId, boolean success, String message, Serializable data)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public static Response success(Request request, String message, Serializable data) {
        return new Response(request.requestId(), true, message, data);
    }

    public static Response failure(Request request, String message) {
        return new Response(request.requestId(), false, message, null);
    }
}
