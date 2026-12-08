package examples.uniqueid;

import com.github.f4b6a3.tsid.Tsid;
import com.github.f4b6a3.tsid.TsidFactory;
import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.ulid.UlidFactory;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LibraryIdsTest {
    @Test
    void jugReturnsStandardV7() {
        var id = LibraryIds.uuid7();
        assertEquals(7, id.version());
        assertEquals(2, id.variant());
    }

    @Test
    void ulidEncodingsRoundTrip() {
        for (var id : new Ulid[]{LibraryIds.ulid(), LibraryIds.monotonicUlid()}) {
            assertEquals(26, id.toString().length());
            assertEquals(16, id.toBytes().length);
            assertEquals(id, Ulid.from(id.toString()));
            assertEquals(id, Ulid.from(id.toBytes()));
        }
    }

    @Test
    void oneMonotonicFactoryIncrementsWithinAFixedTick() {
        var factory = UlidFactory.newMonotonicInstance(new Random(42), () -> 1_700_000_000_000L);
        Ulid first = factory.create();
        Ulid second = factory.create();
        assertEquals(first.getTime(), second.getTime());
        assertEquals(first.increment(), second);
        assertTrue(first.toString().compareTo(second.toString()) < 0);
    }

    @Test
    void tsidCarriesIntoLogicalTimeWhenTheClockStalls() {
        var clock = new AtomicLong(Tsid.TSID_EPOCH + 100);
        var factory = TsidFactory.builder().withNodeBits(10).withNode(7)
                .withTimeFunction(clock::get).withRandomFunction(() -> 4095).build();
        var lastInBucket = factory.create();
        assertEquals(clock.get(), lastInBucket.getUnixMilliseconds());
        var carried = factory.create();
        assertEquals(clock.get() + 1, carried.getUnixMilliseconds());
        assertEquals(0, carried.toLong() & 4095);
        clock.decrementAndGet();
        assertEquals(carried.toLong() + 1, factory.create().toLong());
    }

    @Test
    void tsidRoundTripsWithConfiguredNode() {
        var id = LibraryIds.tsid();
        assertEquals(13, id.toString().length());
        assertEquals(8, id.toBytes().length);
        assertEquals(id, Tsid.from(id.toString()));
        assertEquals(id, Tsid.from(id.toLong()));
        assertEquals(7, (id.toLong() >>> 12) & 1023);
    }
}
