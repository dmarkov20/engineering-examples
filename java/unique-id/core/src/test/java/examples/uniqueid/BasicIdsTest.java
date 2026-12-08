package examples.uniqueid;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BasicIdsTest {
    @Test
    void repeatedTickAndRollbackReplayTimestamps() {
        var clock = new AtomicLong(1000);
        var ids = new TimestampIds(clock::get);
        long first = ids.nextId();
        assertEquals(first, ids.nextId());
        clock.incrementAndGet();
        assertEquals(first + 1, ids.nextId());
        clock.decrementAndGet();
        assertEquals(first, ids.nextId());
    }

    @Test
    void threadIdRepeatsWithinATick() {
        String id = ThreadIds.nextId(() -> 1000);
        assertEquals("1000-" + Thread.currentThread().threadId(), id);
        assertEquals(id, ThreadIds.nextId(() -> 1000));
    }

    @Test
    void sharedAndIndependentCounters() {
        long first = CounterIds.nextId();
        assertEquals(first + 1, CounterIds.nextId());
        assertEquals(new AtomicLong().incrementAndGet(), new AtomicLong().incrementAndGet());
        assertEquals(Long.MIN_VALUE, new AtomicLong(Long.MAX_VALUE).incrementAndGet());
    }

    @Test
    void identicalSeedsReplayEveryWidth() {
        var first = new Random(17);
        var second = new Random(17);
        assertEquals(RandomIds.bits32(first), RandomIds.bits32(second));
        assertEquals(RandomIds.bits64(first), RandomIds.bits64(second));
        var wide = RandomIds.bits128(first);
        assertEquals(wide, RandomIds.bits128(second));
        assertEquals(32, wide.hex().length());
        assertEquals("0000000000000000ffffffffffffffff", new RandomIds.Bits128(0, -1).hex());
    }

    @Test
    void probabilityAtTheBoundaries() {
        assertEquals(0, CollisionProbability.atLeastOne(0, 16));
        assertEquals(0, CollisionProbability.atLeastOne(1, 16));
        assertEquals(1, CollisionProbability.atLeastOne(3, 1));
        assertEquals(0.5, CollisionProbability.atLeastOne(2, 1));
        assertEquals(Math.scalb(1.0, -128), CollisionProbability.atLeastOne(2, 128));
        assertEquals(0.68781, CollisionProbability.atLeastOne(100_000, 32), 0.00001);
        assertThrows(IllegalArgumentException.class, () -> CollisionProbability.expectedPairs(-1, 8));
        assertThrows(IllegalArgumentException.class, () -> CollisionProbability.expectedPairs(10, 0));
    }

    @Test
    void repeatedObservationsDifferFromCollidingPairs() {
        var sample = CollisionProbability.experiment(10, 1, 42);
        assertEquals(2, sample.distinct());
        assertEquals(8, sample.repeats());
        assertTrue(sample.pairs() > sample.repeats());
        assertEquals(sample, CollisionProbability.experiment(10, 1, 42));
        assertEquals(22.5, CollisionProbability.expectedPairs(10, 1));
    }

    @Test
    void identicalHashInputsAndShortHashCollisions() throws Exception {
        String input = CompositeIds.fullRandom(123, 4, 5, 6);
        for (String algorithm : new String[]{"MD5", "SHA-256"}) {
            assertEquals(HashIds.digest(algorithm, input), HashIds.digest(algorithm, new String(input)));
        }
        assertEquals("Aa".hashCode(), "BB".hashCode());
        var collision = HashIds.truncatedCollision();
        assertNotEquals(collision.first(), collision.second());
        for (String value : new String[]{collision.first(), collision.second()}) {
            assertTrue(HashIds.digest("SHA-256", value).startsWith(collision.prefix()));
        }
    }

    @Test
    void dnsNamespaceMatchesRfcV3Vector() {
        UUID dns = UUID.fromString("6ba7b810-9dad-11d1-80b4-00c04fd430c8");
        UUID id = UuidIds.named(dns, "www.example.com");
        assertEquals(UUID.fromString("5df41881-3aed-3515-88a7-2f4a814cf09e"), id);
        assertEquals(3, id.version());
        assertEquals(2, id.variant());
        assertEquals(id, UuidIds.named(dns, "www.example.com"));
    }

    @Test
    void uuidV4BitsAndBinaryRoundTrip() {
        UUID id = UUID.randomUUID();
        assertEquals(4, id.version());
        assertEquals(2, id.variant());
        assertEquals(36, id.toString().length());
        assertEquals(16, UuidIds.binary(id).length);
        assertEquals(id, UuidIds.fromBinary(UuidIds.binary(id)));
        assertThrows(IllegalArgumentException.class, () -> UuidIds.fromBinary(new byte[15]));
    }
}
