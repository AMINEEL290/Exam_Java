package ma.reservation.dao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    @Test
    void passwordIsStoredAsSaltedHashAndVerified() throws Exception {
        String password = "une-phrase-secrete-123";
        String encoded = PasswordHasher.hash(password);

        assertFalse(encoded.contains(password));
        assertTrue(PasswordHasher.verify(password, encoded));
        assertFalse(PasswordHasher.verify(password + "x", encoded));
    }
}
