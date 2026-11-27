package ma.reservation.client;

import ma.reservation.network.Request;
import ma.reservation.network.Response;

import java.io.Closeable;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

public final class ReservationClient implements Closeable {
    public static final int PORT = 5000;
    private final String host;
    private Socket socket;
    private ObjectOutputStream output;
    private ObjectInputStream input;

    public ReservationClient(String host) {
        this.host = Objects.requireNonNull(host, "host");
    }

    public synchronized void connect() throws IOException {
        close();
        Socket newSocket = new Socket();
        try {
            newSocket.connect(new InetSocketAddress(host, PORT), 5_000);
            newSocket.setSoTimeout(15_000);
            ObjectOutputStream newOutput = new ObjectOutputStream(newSocket.getOutputStream());
            newOutput.flush();
            ObjectInputStream newInput = new ObjectInputStream(newSocket.getInputStream());
            newInput.setObjectInputFilter(SerializationFilters.create());
            socket = newSocket;
            output = newOutput;
            input = newInput;
        } catch (IOException ex) {
            newSocket.close();
            throw ex;
        }
    }

    public synchronized Response send(Request request) throws IOException, ClassNotFoundException {
        if (socket == null || socket.isClosed() || output == null || input == null) {
            throw new IOException("La connexion au serveur n'est pas établie.");
        }
        output.writeObject(request);
        output.flush();
        output.reset();
        Object response = input.readObject();
        if (!(response instanceof Response result)) {
            throw new IOException("Réponse invalide reçue du serveur.");
        }
        return result;
    }

    @Override
    public synchronized void close() throws IOException {
        IOException failure = null;
        if (input != null) {
            try {
                input.close();
            } catch (IOException ex) {
                failure = ex;
            }
        }
        if (output != null) {
            try {
                output.close();
            } catch (IOException ex) {
                if (failure == null) {
                    failure = ex;
                } else {
                    failure.addSuppressed(ex);
                }
            }
        }
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ex) {
                if (failure == null) {
                    failure = ex;
                } else {
                    failure.addSuppressed(ex);
                }
            }
        }
        socket = null;
        output = null;
        input = null;
        if (failure != null) {
            throw failure;
        }
    }
}
