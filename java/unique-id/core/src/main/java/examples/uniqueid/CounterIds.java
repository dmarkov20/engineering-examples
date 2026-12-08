package examples.uniqueid;

import java.util.concurrent.atomic.AtomicLong;

public final class CounterIds {
    private static final AtomicLong SEQUENCE = new AtomicLong();

    public static long nextId() {
        return SEQUENCE.incrementAndGet();
    }

    public static void main(String[] args) {
        System.out.printf("shared counter: %d, %d%n", nextId(), nextId());
        var first = new AtomicLong();
        var second = new AtomicLong();
        System.out.printf("independent counters: %d, %d%n", first.incrementAndGet(), second.incrementAndGet());
        var nearLimit = new AtomicLong(Long.MAX_VALUE - 1);
        System.out.printf("signed boundary: %d, %d%n", nearLimit.incrementAndGet(), nearLimit.incrementAndGet());
    }
}
