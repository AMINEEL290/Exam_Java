package ma.reservation.client;

import ma.reservation.model.Utilisateur;
import ma.reservation.network.Request;
import ma.reservation.network.Response;

import java.io.IOException;
import java.util.Objects;

public final class ClientSession implements AutoCloseable {
    private final ReservationClient client;
    private final Utilisateur user;

    public ClientSession(ReservationClient client, Utilisateur user) {
        this.client = Objects.requireNonNull(client);
        this.user = Objects.requireNonNull(user);
    }

    public Utilisateur user() {
        return user;
    }

    public Response send(Request request) throws IOException, ClassNotFoundException {
        return client.send(request);
    }

    @Override
    public void close() throws IOException {
        client.close();
    }
}
