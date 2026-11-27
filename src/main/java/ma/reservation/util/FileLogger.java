package ma.reservation.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class FileLogger {
    private static final Path LOG_FILE = Path.of("logs.txt");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private FileLogger() {
    }

    public static synchronized void log(String user, String operation, boolean success) {
        String safeUser = user == null || user.isBlank() ? "ANONYME" : user.replaceAll("[\\r\\n|]", "_");
        String safeOperation = operation.replaceAll("[\\r\\n|]", "_");
        String line = FORMAT.format(LocalDateTime.now()) + " | " + safeUser + " | "
                + safeOperation + " | " + (success ? "SUCCESS" : "FAILURE") + System.lineSeparator();
        try {
            Files.writeString(LOG_FILE, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            System.err.println("Impossible d'écrire dans logs.txt : " + ex.getMessage());
        }
    }
}
