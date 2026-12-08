package examples.uniqueid;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/** Controlled inputs, including deliberately replayed generator state. */
public final class CompositeExperiment {
    private static final long TIME = 1_700_000_000_000L;
    private static final long PID = 1234;
    private static final long THREAD = 21;

    record Input(long time, long pid, long thread, long random, long counter) {
        String timeRandom() { return CompositeIds.timeRandom(time, random); }
        String processRandom() { return CompositeIds.processRandom(time, pid, random); }
        String fullRandom() { return CompositeIds.fullRandom(time, pid, thread, random); }
        String fullCounter() { return CompositeIds.fullCounter(time, pid, thread, counter); }
    }

    record Scenario(String name, List<Input> inputs) {
        long[] distinct() {
            return new long[]{
                    inputs.stream().map(Input::timeRandom).distinct().count(),
                    inputs.stream().map(Input::processRandom).distinct().count(),
                    inputs.stream().map(Input::fullRandom).distinct().count(),
                    inputs.stream().map(Input::fullCounter).distinct().count()
            };
        }
    }

    private static Input freshContext() {
        var random = new Random(42);
        var counter = new AtomicLong();
        return new Input(TIME, PID, THREAD, random.nextLong(), counter.incrementAndGet());
    }

    static List<Scenario> scenarios() {
        var first = new Input(TIME, PID, THREAD, 42, 1);
        var shared = new AtomicLong();
        var rollbackSequence = new AtomicLong();
        return List.of(
                new Scenario("Identical fields", List.of(first, first)),
                new Scenario("Different PID", List.of(first, new Input(TIME, PID + 1, THREAD, 42, 1))),
                new Scenario("Different thread", List.of(first, new Input(TIME, PID, THREAD + 1, 42, 1))),
                new Scenario("Different random", List.of(first, new Input(TIME, PID, THREAD, 43, 1))),
                new Scenario("Different time", List.of(first, new Input(TIME + 1, PID, THREAD, 42, 1))),
                new Scenario("Clock rollback", List.of(new Input(1000, PID, THREAD, 42, rollbackSequence.incrementAndGet()),
                        new Input(1001, PID, THREAD, 42, rollbackSequence.incrementAndGet()),
                        new Input(1000, PID, THREAD, 42, rollbackSequence.incrementAndGet()))),
                new Scenario("Restart (simulated PID reuse)", List.of(freshContext(), freshContext())),
                new Scenario("Two hosts (simulated)", List.of(freshContext(), freshContext())),
                new Scenario("One shared counter", List.of(
                        new Input(TIME, PID, THREAD, 42, shared.incrementAndGet()),
                        new Input(TIME, PID, THREAD, 42, shared.incrementAndGet()))),
                new Scenario("Two independent counters", List.of(
                        new Input(TIME, PID, THREAD, 42, new AtomicLong().incrementAndGet()),
                        new Input(TIME, PID, THREAD, 42, new AtomicLong().incrementAndGet())))
        );
    }

    public static void main(String[] args) {
        System.out.println("Distinct IDs among N calls (a count below N indicates a repeat)");
        System.out.printf("%-31s %2s %6s %8s %10s %10s%n", "Scenario", "N", "time+R", "+PID+R", "+PID+TID+R", "+PID+TID+C");
        for (var scenario : scenarios()) {
            long[] n = scenario.distinct();
            System.out.printf(Locale.ROOT, "%-31s %2d %6d %8d %10d %10d%n",
                    scenario.name(), scenario.inputs().size(), n[0], n[1], n[2], n[3]);
        }
    }
}
