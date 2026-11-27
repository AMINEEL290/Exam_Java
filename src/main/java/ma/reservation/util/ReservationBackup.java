package ma.reservation.util;

import ma.reservation.client.SerializationFilters;
import ma.reservation.model.Reservation;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ReservationBackup {
    private ReservationBackup() {
    }

    public static void write(List<Reservation> reservations, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(file))) {
            output.writeObject(new ArrayList<>(reservations));
        }
    }

    public static List<Reservation> read(Path file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file))) {
            input.setObjectInputFilter(SerializationFilters.create());
            Object data = input.readObject();
            if (!(data instanceof List<?> values)) {
                throw new IOException("Le fichier ne contient pas une liste de réservations.");
            }
            List<Reservation> reservations = new ArrayList<>();
            for (Object value : values) {
                if (!(value instanceof Reservation reservation)) {
                    throw new IOException("Le fichier contient un élément qui n'est pas une réservation.");
                }
                reservations.add(reservation);
            }
            return List.copyOf(reservations);
        }
    }
}
