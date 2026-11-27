package ma.reservation.dao;

import ma.reservation.model.Reservation;
import ma.reservation.model.Role;
import ma.reservation.model.Salle;
import ma.reservation.model.StatutReservation;
import ma.reservation.service.BusinessException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "RESERVATION_TEST_DB_URL", matches = ".+")
class ReservationConcurrencyTest {
    @BeforeAll
    static void configureTestDatabase() {
        System.setProperty("db.url", System.getenv("RESERVATION_TEST_DB_URL"));
        System.setProperty("db.user", System.getenv("RESERVATION_TEST_DB_USER"));
        System.setProperty("db.password", System.getenv("RESERVATION_TEST_DB_PASSWORD"));
    }

    @Test
    void overlappingRequestsAreSerializedAndAdjacentRequestsAreAccepted() throws Exception {
        String suffix = UUID.randomUUID().toString();
        UtilisateurDAO users = new UtilisateurDAO();
        SalleDAO rooms = new SalleDAO();
        ReservationDAO reservations = new ReservationDAO();
        long firstUser = -1;
        long secondUser = -1;
        long roomId = -1;
        try {
            String firstEmail = "test-a-" + suffix + "@example.invalid";
            String secondEmail = "test-b-" + suffix + "@example.invalid";
            users.create("Test A", firstEmail, "test-password-123", Role.UTILISATEUR);
            firstUser = userId(firstEmail);
            users.create("Test B", secondEmail, "test-password-123", Role.UTILISATEUR);
            secondUser = userId(secondEmail);
            roomId = rooms.create(new Salle(0, "Test " + suffix, "Test", 2, true));
            final long concurrentRoom = roomId;
            final long concurrentFirstUser = firstUser;
            final long concurrentSecondUser = secondUser;

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Future<Boolean> first = pool.submit(() -> tryCreate(
                        reservations, concurrentFirstUser, concurrentRoom,
                        LocalTime.of(9, 0), LocalTime.of(10, 30), ready, start));
                Future<Boolean> second = pool.submit(() -> tryCreate(
                        reservations, concurrentSecondUser, concurrentRoom,
                        LocalTime.of(10, 0), LocalTime.of(11, 0), ready, start));
                ready.await();
                start.countDown();
                assertNotEquals(first.get(), second.get(), "exactement une demande qui se chevauche doit réussir");

                LocalDate adjacentDate = LocalDate.now().plusDays(1);
                long firstAdjacent = reservations.create(reservation(
                        concurrentFirstUser, concurrentRoom, adjacentDate,
                        LocalTime.of(8, 0), LocalTime.of(9, 0)));
                reservations.create(reservation(concurrentSecondUser, concurrentRoom, adjacentDate,
                        LocalTime.of(9, 0), LocalTime.of(10, 0)));
                assertEquals(2, activeCount(concurrentRoom, adjacentDate));
                assertTrue(reservations.update(new Reservation(firstAdjacent,
                        concurrentFirstUser, "Test", concurrentRoom, "Test", adjacentDate,
                        LocalTime.of(8, 0), LocalTime.of(9, 0), "Modification sans conflit",
                        StatutReservation.CONFIRMEE)));
                assertThrows(BusinessException.class, () -> reservations.update(new Reservation(firstAdjacent,
                        concurrentFirstUser, "Test", concurrentRoom, "Test", adjacentDate,
                        LocalTime.of(9, 0), LocalTime.of(10, 0), "Modification en conflit",
                        StatutReservation.CONFIRMEE)));
            } finally {
                pool.shutdownNow();
            }
        } finally {
            removeFixtures(roomId, firstUser, secondUser);
        }
    }

    private static boolean tryCreate(ReservationDAO dao, long userId, long roomId,
                                     LocalTime startTime, LocalTime endTime,
                                     CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        start.await();
        try {
            dao.create(reservation(userId, roomId, LocalDate.now().plusDays(2), startTime, endTime));
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }

    private static Reservation reservation(long userId, long roomId, LocalDate date,
                                           LocalTime start, LocalTime end) {
        return new Reservation(0, userId, "Test", roomId, "Test", date,
                start, end, "Test concurrentiel", StatutReservation.CONFIRMEE);
    }

    private static long userId(String email) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM \"Utilisateur\" WHERE email = ?")) {
            statement.setString(1, email);
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private static long activeCount(long roomId, LocalDate date) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT count(*) FROM \"Reservation\" WHERE \"idSalle\" = ? "
                             + "AND \"date\" = ? AND statut = 'CONFIRMEE'")) {
            statement.setLong(1, roomId);
            statement.setObject(2, date);
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private static void removeFixtures(long roomId, long firstUser, long secondUser) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (firstUser > 0) {
                deleteForUser(connection, firstUser);
            }
            if (secondUser > 0) {
                deleteForUser(connection, secondUser);
            }
            if (roomId > 0) {
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM \"Salle\" WHERE id = ?")) {
                    statement.setLong(1, roomId);
                    statement.executeUpdate();
                }
            }
            if (firstUser > 0) {
                deleteUser(connection, firstUser);
            }
            if (secondUser > 0) {
                deleteUser(connection, secondUser);
            }
        }
    }

    private static void deleteForUser(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM \"Reservation\" WHERE \"idUtilisateur\" = ?")) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    private static void deleteUser(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM \"Utilisateur\" WHERE id = ?")) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }
}
