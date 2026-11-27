package ma.reservation.network;

import ma.reservation.client.SerializationFilters;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProtocolSerializationTest {
    @Test
    void requestAndResponsePayloadsRoundTripThroughRestrictedObjectStream() throws Exception {
        Request request = new Request(Action.CREATE_RESERVATION,
                new ReservationData(0, 7, LocalDate.of(2026, 11, 27),
                        LocalTime.of(9, 0), LocalTime.of(10, 0), "Réunion"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(request);
        }

        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            input.setObjectInputFilter(SerializationFilters.create());
            assertEquals(request, input.readObject());
        }
    }
}
