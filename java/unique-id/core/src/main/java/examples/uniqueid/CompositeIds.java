package examples.uniqueid;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

public final class CompositeIds {
    private static final long PID = ProcessHandle.current().pid();

    public static String timeRandom(long time, long random) {
        return time + "-" + Long.toUnsignedString(random, 16);
    }

    public static String processRandom(long time, long pid, long random) {
        return time + "-" + pid + "-" + Long.toUnsignedString(random, 16);
    }

    public static String fullRandom(long time, long pid, long thread, long random) {
        return time + "-" + pid + "-" + thread + "-" + Long.toUnsignedString(random, 16);
    }

    public static String fullCounter(long time, long pid, long thread, long counter) {
        return time + "-" + pid + "-" + thread + "-" + Long.toUnsignedString(counter);
    }

    public static String nextTimeRandom() {
        return timeRandom(System.currentTimeMillis(), ThreadLocalRandom.current().nextLong());
    }

    public static String nextProcessRandom() {
        return processRandom(System.currentTimeMillis(), PID, ThreadLocalRandom.current().nextLong());
    }

    public static String nextFullRandom() {
        return fullRandom(System.currentTimeMillis(), PID, Thread.currentThread().threadId(),
                ThreadLocalRandom.current().nextLong());
    }

    public static String nextFullCounter() {
        return fullCounter(System.currentTimeMillis(), PID, Thread.currentThread().threadId(), CounterIds.nextId());
    }

    public static String nextId() {
        return nextFullRandom();
    }

    private static Supplier<String> generator(String variant) {
        return switch (variant) {
            case "time-random" -> CompositeIds::nextTimeRandom;
            case "process-random" -> CompositeIds::nextProcessRandom;
            case "full-random" -> CompositeIds::nextFullRandom;
            case "full-counter" -> CompositeIds::nextFullCounter;
            default -> throw new IllegalArgumentException("Unknown composite variant: " + variant);
        };
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            long time = System.currentTimeMillis();
            long thread = Thread.currentThread().threadId();
            long random = ThreadLocalRandom.current().nextLong();
            System.out.println(timeRandom(time, random));
            System.out.println(processRandom(time, PID, random));
            System.out.println(fullRandom(time, PID, thread, random));
            System.out.println(fullCounter(time, PID, thread, CounterIds.nextId()));
            return;
        }
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected one variant or lengths");
        }
        if (!args[0].equals("lengths")) {
            System.out.println(generator(args[0]).get());
            return;
        }
        for (String variant : List.of("time-random", "process-random", "full-random", "full-counter")) {
            var next = generator(variant);
            var lengths = new IntSummaryStatistics();
            for (int i = 0; i < 1000; i++) {
                lengths.accept(next.get().length());
            }
            System.out.printf("%s: %d..%d characters in %d calls%n",
                    variant, lengths.getMin(), lengths.getMax(), lengths.getCount());
        }
    }
}
