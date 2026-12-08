package examples.uniqueid;

import java.time.Instant;
import java.util.function.LongSupplier;

public final class SnowflakeIds {
    public static final long EPOCH = Instant.parse("2024-01-01T00:00:00Z").toEpochMilli();
    public static final int TIME_BITS = 41;
    public static final int NODE_BITS = 10;
    public static final int SEQUENCE_BITS = 12;
    public static final long MAX_OFFSET = (1L << TIME_BITS) - 1;
    public static final int MAX_NODE = (1 << NODE_BITS) - 1;
    public static final int MAX_SEQUENCE = (1 << SEQUENCE_BITS) - 1;
    private static final int NODE_SHIFT = SEQUENCE_BITS;
    private static final int TIMESTAMP_SHIFT = NODE_BITS + SEQUENCE_BITS;

    private final long node;
    private final LongSupplier clock;
    private long lastTime = -1;
    private int sequence;

    public SnowflakeIds(int node, LongSupplier clock) {
        if (node < 0 || node > MAX_NODE) {
            throw new IllegalArgumentException("Node must be between 0 and " + MAX_NODE);
        }
        this.node = node;
        this.clock = clock;
    }

    public synchronized long nextId() {
        long now = clock.getAsLong();
        if (now < EPOCH || now > EPOCH + MAX_OFFSET) {
            throw new IllegalStateException("Timestamp outside 41-bit epoch window");
        }
        if (now < lastTime) {
            throw new IllegalStateException("Clock moved backwards");
        }
        if (now == lastTime && sequence == MAX_SEQUENCE) {
            throw new IllegalStateException("Sequence exhausted for this millisecond");
        }
        sequence = now == lastTime ? sequence + 1 : 0;
        lastTime = now;
        return ((now - EPOCH) << TIMESTAMP_SHIFT) | (node << NODE_SHIFT) | sequence;
    }

    public record Fields(long epochMillis, int node, int sequence) {}

    public static Fields decode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("Expected a zero sign bit");
        }
        return new Fields(EPOCH + (value >>> TIMESTAMP_SHIFT),
                (int) (value >>> NODE_SHIFT) & MAX_NODE, (int) value & MAX_SEQUENCE);
    }

    public static void main(String[] args) {
        var generator = new SnowflakeIds(7, System::currentTimeMillis);
        long value = generator.nextId();
        System.out.printf("%d -> %s%n", value, decode(value));
    }
}
