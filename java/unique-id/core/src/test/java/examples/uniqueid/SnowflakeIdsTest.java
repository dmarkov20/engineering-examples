package examples.uniqueid;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static examples.uniqueid.SnowflakeIds.*;
import static org.junit.jupiter.api.Assertions.*;

class SnowflakeIdsTest {
    @Test
    void fieldsRoundTripAtBothEnds() {
        assertEquals(0L, new SnowflakeIds(0, () -> EPOCH).nextId());
        var ids = new SnowflakeIds(MAX_NODE, () -> EPOCH + MAX_OFFSET);
        long value = 0;
        for (int i = 0; i <= MAX_SEQUENCE; i++) {
            value = ids.nextId();
            assertEquals(new Fields(EPOCH + MAX_OFFSET, MAX_NODE, i), decode(value));
        }
        assertEquals(Long.MAX_VALUE, value);
        assertThrows(IllegalArgumentException.class, () -> decode(-1));
    }

    @Test
    void rejectsUnrepresentableNodesAndTimes() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIds(-1, () -> EPOCH));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIds(MAX_NODE + 1, () -> EPOCH));
        for (long time : new long[]{Long.MIN_VALUE, EPOCH - 1, EPOCH + MAX_OFFSET + 1, Long.MAX_VALUE}) {
            assertThrows(IllegalStateException.class, () -> new SnowflakeIds(0, () -> time).nextId());
        }
    }

    @Test
    void rejectedCallsDoNotConsumeOrResetSequence() {
        var clock = new AtomicLong(EPOCH + 1);
        var ids = new SnowflakeIds(9, clock::get);
        long first = ids.nextId();
        clock.decrementAndGet();
        assertThrows(IllegalStateException.class, ids::nextId);
        clock.incrementAndGet();
        assertEquals(first + 1, ids.nextId());
        for (int i = 2; i <= MAX_SEQUENCE; i++) {
            ids.nextId();
        }
        assertThrows(IllegalStateException.class, ids::nextId);
        assertThrows(IllegalStateException.class, ids::nextId);
        clock.incrementAndGet();
        assertEquals(new Fields(clock.get(), 9, 0), decode(ids.nextId()));
    }

    @Test
    void independentGeneratorsNeedDistinctNodeAssignments() {
        var first = new SnowflakeIds(0, () -> EPOCH);
        long original = first.nextId();
        assertNotEquals(original, new SnowflakeIds(1, () -> EPOCH).nextId());
        assertEquals(original, new SnowflakeIds(0, () -> EPOCH).nextId());
    }
}
