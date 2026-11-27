package ma.reservation.util;

import ma.reservation.model.Reservation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class CsvExporter {
    private CsvExporter() {
    }

    public static Path export(List<Reservation> reservations, Path directory) throws IOException {
        Files.createDirectories(directory);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = directory.resolve("reservations-" + timestamp + ".csv");
        StringBuilder csv = new StringBuilder("\uFEFF");
        appendRow(csv, List.of("Identifiant", "Utilisateur", "Salle", "Date",
                "Heure de début", "Heure de fin", "Motif", "Statut"));
        for (Reservation reservation : reservations) {
            appendRow(csv, List.of(
                    Long.toString(reservation.id()),
                    reservation.nomUtilisateur(),
                    reservation.nomSalle(),
                    reservation.date().toString(),
                    reservation.heureDebut().toString(),
                    reservation.heureFin().toString(),
                    reservation.motif(),
                    reservation.statut().name()));
        }
        Files.writeString(file, csv, StandardCharsets.UTF_8);
        return file;
    }

    private static void appendRow(StringBuilder output, List<String> fields) {
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                output.append(';');
            }
            output.append('"').append(fields.get(i).replace("\"", "\"\"")).append('"');
        }
        output.append("\r\n");
    }
}
