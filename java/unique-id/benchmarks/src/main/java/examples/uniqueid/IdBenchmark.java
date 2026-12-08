package examples.uniqueid;

import com.github.f4b6a3.ulid.Ulid;
import com.github.f4b6a3.tsid.Tsid;
import java.security.SecureRandom;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;

@State(Scope.Benchmark)
@BenchmarkMode({Mode.Throughput, Mode.AverageTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(2)
@Warmup(iterations = 3)
@Measurement(iterations = 5)
public class IdBenchmark {
    private final TimestampIds timestamps = new TimestampIds(System::currentTimeMillis);
    private final Random sharedRandom = new Random();
    private final SecureRandom secureRandom = new SecureRandom();
    // Read under the Snowflake generator's lock. Advance after exactly 4096 calls.
    private long calls;
    private final SnowflakeIds snowflake = new SnowflakeIds(7,
            () -> SnowflakeIds.EPOCH + (calls++ >>> SnowflakeIds.SEQUENCE_BITS));

    @State(Scope.Thread)
    public static class PerThread {
        final SplittableRandom random = new SplittableRandom();
        private static final int SIZE = 256;
        final UUID[] uuids = new UUID[SIZE];
        final Ulid[] ulids = new Ulid[SIZE];
        final Tsid[] tsids = new Tsid[SIZE];
        private int index;

        @Setup
        public void prepare() {
            for (int i = 0; i < SIZE; i++) {
                uuids[i] = UUID.randomUUID();
                ulids[i] = LibraryIds.ulid();
                tsids[i] = LibraryIds.tsid();
            }
        }

        int nextIndex() {
            return index++ & (SIZE - 1);
        }
    }

    @Benchmark
    public long timestamp() {
        return timestamps.nextId();
    }

    @Benchmark
    public long counter() {
        return CounterIds.nextId();
    }

    @Benchmark
    public String timeRandomText() {
        return CompositeIds.nextTimeRandom();
    }

    @Benchmark
    public String processRandomText() {
        return CompositeIds.nextProcessRandom();
    }

    @Benchmark
    public String fullRandomText() {
        return CompositeIds.nextFullRandom();
    }

    @Benchmark
    public String fullCounterText() {
        return CompositeIds.nextFullCounter();
    }

    @Benchmark
    public long sharedRandom64() {
        return RandomIds.bits64(sharedRandom);
    }

    @Benchmark
    public long threadLocal64() {
        return RandomIds.bits64(ThreadLocalRandom.current());
    }

    @Benchmark
    public long split64(PerThread thread) {
        return RandomIds.bits64(thread.random);
    }

    @Benchmark
    public RandomIds.Bits128 secure128() {
        return RandomIds.bits128(secureRandom);
    }

    @Benchmark
    public long snowflakeSimulatedClock() {
        return snowflake.nextId();
    }

    @Benchmark
    public UUID uuid4() {
        return UUID.randomUUID();
    }

    @Benchmark
    public String formatUuid(PerThread thread) {
        return thread.uuids[thread.nextIndex()].toString();
    }

    @Benchmark
    public String uuid4Text() {
        return UUID.randomUUID().toString();
    }

    @Benchmark
    public UUID jugUuid7() {
        return LibraryIds.uuid7();
    }

    @Benchmark
    public Ulid ulid() {
        return LibraryIds.ulid();
    }

    @Benchmark
    public long tsidLong() {
        return LibraryIds.tsid().toLong();
    }

    @Benchmark
    public String jugUuid7Text() {
        return LibraryIds.uuid7().toString();
    }

    @Benchmark
    public String ulidText() {
        return LibraryIds.ulid().toString();
    }

    @Benchmark
    public String tsidText() {
        return LibraryIds.tsid().toString();
    }

    @Benchmark
    public String formatUlid(PerThread thread) {
        return thread.ulids[thread.nextIndex()].toString();
    }

    @Benchmark
    public String formatTsid(PerThread thread) {
        return thread.tsids[thread.nextIndex()].toString();
    }
}
