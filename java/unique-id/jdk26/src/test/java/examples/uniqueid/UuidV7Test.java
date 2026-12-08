package examples.uniqueid;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UuidV7Test {
    @Test
    void fixedAndBoundaryMillisecondsRoundTrip() {
        for (long millis : new long[]{0, 123, 123, (1L << 48) - 1}) {
            var id = UUID.ofEpochMillis(millis);
            assertEquals(7, id.version());
            assertEquals(2, id.variant());
            assertEquals(millis, UuidV7.epochMillis(id));
            assertThrows(UnsupportedOperationException.class, id::timestamp);
        }
        assertThrows(IllegalArgumentException.class, () -> UuidV7.epochMillis(UUID.randomUUID()));
    }

    @Test
    void canonicalTextAndSignedUuidComparisonDifferAtTheSignBit() {
        UUID earlier = UUID.ofEpochMillis((1L << 47) - 1);
        UUID later = UUID.ofEpochMillis(1L << 47);
        assertTrue(earlier.toString().compareTo(later.toString()) < 0);
        assertTrue(earlier.compareTo(later) > 0);
    }

    @Test
    void invalidMillisecondsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> UUID.ofEpochMillis(-1));
        assertThrows(IllegalArgumentException.class, () -> UUID.ofEpochMillis(1L << 48));
    }

    @Test
    void canonicalTextFollowsSuppliedTimeAcrossRollback() {
        var first = UUID.ofEpochMillis(1000);
        var afterRollback = UUID.ofEpochMillis(999);
        assertTrue(afterRollback.toString().compareTo(first.toString()) < 0);
    }
}
