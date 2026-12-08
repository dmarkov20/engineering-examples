package examples.uniqueid;

import java.util.HashSet;
import java.util.function.LongSupplier;

public final class TimestampIds {
    private final LongSupplier clock;

    public TimestampIds(LongSupplier clock) {
        this.clock = clock;
    }

    public long nextId() {
        return clock.getAsLong();
    }

    private static void sample(String label, LongSupplier clock) {
        var ids = new TimestampIds(clock);
        var distinct = new HashSet<Long>();
        int count = 10_000;
        for (int i = 0; i < count; i++) {
            distinct.add(ids.nextId());
        }
        System.out.printf("%s: %d generated, %d distinct%n", label, count, distinct.size());
    }

    public static void main(String[] args) {
        sample("wall clock (ms)", System::currentTimeMillis);
        sample("elapsed clock (ns)", System::nanoTime);
        sample("fixed tick", () -> 1000);
    }
}
