package ma.reservation.util;

import ma.reservation.model.Reservation;
import ma.reservation.model.StatutReservation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationFilesTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void csvQuotesSeparatorsQuotesAccentsAndLineBreaks() throws Exception {
        Reservation reservation = reservation("Salle; « A »", "Motif \"important\"\nDeuxième ligne");

        Path csv = CsvExporter.export(List.of(reservation), temporaryDirectory);
        String content = Files.readString(csv, StandardCharsets.UTF_8);

        assertTrue(content.startsWith("\uFEFF"));
        assertTrue(content.contains("\"Salle; « A »\""));
        assertTrue(content.contains("\"Motif \"\"important\"\"\nDeuxième ligne\""));
    }

    @Test
    void binaryBackupCanBeReadWithoutChangingItsValues() throws Exception {
        List<Reservation> reservations = List.of(reservation("Salle A", "Réunion"));
        Path backup = temporaryDirectory.resolve("reservations.bin");

        ReservationBackup.write(reservations, backup);

        assertEquals(reservations, ReservationBackup.read(backup));
    }

    private static Reservation reservation(String room, String motive) {
        return new Reservation(1, 2, "Amine", 3, room, LocalDate.of(2026, 11, 27),
                LocalTime.of(9, 0), LocalTime.of(10, 0), motive, StatutReservation.CONFIRMEE);
    }
}
