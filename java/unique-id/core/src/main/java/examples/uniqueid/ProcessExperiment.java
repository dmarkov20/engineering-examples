package examples.uniqueid;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Each child starts a fresh JVM, including in the sequential restart experiment. */
public final class ProcessExperiment {
    private static final Set<String> MODES = Set.of("counter", "fixed-time", "live-time",
            "fixed-thread", "same-node", "distinct-nodes", "uuid", "composite-random", "composite-counter",
            "composite-seeded-time", "composite-seeded-process", "composite-seeded-full", "composite-overlap");
    private static final long FIXED = SnowflakeIds.EPOCH + 1000;

    public record Result(int generated, int distinct) {
        public int repeats() {
            return generated - distinct;
        }
    }

    public record Identity(long pid, long threadId) {}
    public record Trial(Result counts, List<Identity> children) {}

    private static Supplier<String> seeded(String mode, Identity caller) {
        var random = new Random(42);
        return switch (mode) {
            case "composite-seeded-time" -> () -> CompositeIds.timeRandom(FIXED, random.nextLong());
            case "composite-seeded-process" -> () -> CompositeIds.processRandom(FIXED, caller.pid(), random.nextLong());
            case "composite-seeded-full" -> () -> CompositeIds.fullRandom(FIXED, caller.pid(), caller.threadId(), random.nextLong());
            case "composite-overlap" -> () -> CompositeIds.fullRandom(FIXED, 1234, 21, random.nextLong());
            default -> throw new IllegalArgumentException(mode);
        };
    }

    private static void writeIds(String mode, int count, int index) {
        var caller = new Identity(ProcessHandle.current().pid(), Thread.currentThread().threadId());
        Supplier<?> next = switch (mode) {
            case "counter" -> CounterIds::nextId;
            case "fixed-time" -> new TimestampIds(() -> FIXED)::nextId;
            case "live-time" -> new TimestampIds(System::currentTimeMillis)::nextId;
            case "fixed-thread" -> () -> ThreadIds.nextId(() -> FIXED);
            case "same-node", "distinct-nodes" ->
                    new SnowflakeIds(mode.equals("same-node") ? 0 : index, () -> FIXED)::nextId;
            case "composite-random" -> CompositeIds::nextFullRandom;
            case "composite-counter" -> CompositeIds::nextFullCounter;
            case "composite-seeded-time", "composite-seeded-process", "composite-seeded-full",
                    "composite-overlap" -> seeded(mode, caller);
            case "uuid" -> java.util.UUID::randomUUID;
            default -> throw new IllegalArgumentException(mode);
        };
        System.out.println(caller.pid() + " " + caller.threadId());
        for (int i = 0; i < count; i++) {
            System.out.println(next.get());
        }
    }

    private record Child(Process process, long deadline) {}

    private static void finish(Child worker) throws InterruptedException {
        Process child = worker.process();
        long remaining = Math.max(0, worker.deadline() - System.nanoTime());
        if (!child.waitFor(remaining, TimeUnit.NANOSECONDS)) {
            throw new IllegalStateException("Child JVM " + child.pid() + " timed out");
        }
        if (child.exitValue() != 0) {
            throw new IllegalStateException("Child JVM " + child.pid() + " exited " + child.exitValue());
        }
    }

    public static Result run(String mode, int processes, int count, boolean restart) throws Exception {
        return investigate(mode, processes, count, restart).counts();
    }

    private static void validate(String mode, int processes, int count) {
        if (!MODES.contains(mode) || processes < 1 || processes > 16 || count < 1 || count > 100_000) {
            throw new IllegalArgumentException("Expected mode " + MODES + ", 1..16 JVMs, 1..100000 IDs per JVM");
        }
        if ((mode.equals("same-node") || mode.equals("distinct-nodes")) && count > SnowflakeIds.MAX_SEQUENCE + 1) {
            throw new IllegalArgumentException("A fixed Snowflake bucket holds 4096 IDs per node");
        }
    }

    private static Identity identity(String header, long childPid) throws IOException {
        String[] parts = header == null ? new String[0] : header.split(" ");
        if (parts.length != 2 || !Long.toString(childPid).equals(parts[0])) {
            throw new IOException("Missing or invalid identity from child " + childPid);
        }
        return new Identity(childPid, Long.parseLong(parts[1]));
    }

    public static Trial investigate(String mode, int processes, int count, boolean restart) throws Exception {
        validate(mode, processes, count);
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classes = Path.of(ProcessExperiment.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI()).toString();
        try (var resources = new ChildResources()) {
            for (int i = 0; i < processes; i++) {
                Path output = Files.createTempFile("unique-id-child-", ".txt");
                resources.outputs.add(output);
                Process child = new ProcessBuilder(java, "-cp", classes, ProcessExperiment.class.getName(),
                        "--child", mode, Integer.toString(count), Integer.toString(i))
                        .redirectOutput(output.toFile()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
                var worker = new Child(child, System.nanoTime() + TimeUnit.SECONDS.toNanos(15));
                resources.children.add(worker);
                if (restart) {
                    finish(worker);
                }
            }
            var distinct = new HashSet<String>();
            var identities = new ArrayList<Identity>();
            int generated = 0;
            for (int i = 0; i < resources.children.size(); i++) {
                finish(resources.children.get(i));
                try (var lines = Files.newBufferedReader(resources.outputs.get(i))) {
                    identities.add(identity(lines.readLine(), resources.children.get(i).process().pid()));
                    int received = 0;
                    for (String line; (line = lines.readLine()) != null; received++) {
                        if (received >= count || line.isEmpty()) {
                            throw new IllegalStateException("Unexpected output from child " + resources.children.get(i).process().pid());
                        }
                        distinct.add(line);
                    }
                    if (received != count) {
                        throw new IllegalStateException("Child emitted " + received + " lines, expected " + count);
                    }
                    generated += received;
                }
            }
            return new Trial(new Result(generated, distinct.size()), List.copyOf(identities));
        }
    }

    static final class ChildResources implements Closeable {
        private final List<Child> children = new ArrayList<>();
        final List<Path> outputs = new ArrayList<>();

        @Override
        public void close() throws IOException {
            IOException first = null;
            // Signal all children before waiting for any one of them.
            for (Child child : children) {
                try {
                    if (child.process().isAlive()) {
                        child.process().destroyForcibly();
                    }
                } catch (RuntimeException failure) {
                    first = record(first, "Terminating child " + child.process().pid(), failure);
                }
            }
            for (int i = 0; i < outputs.size(); i++) {
                Path output = outputs.get(i);
                try {
                    if (i < children.size() && children.get(i).process().isAlive()) {
                        // Bounded, uninterruptible join so an interrupted experiment can still clean up.
                        children.get(i).process().onExit().orTimeout(5, TimeUnit.SECONDS).join();
                    }
                    Files.deleteIfExists(output);
                } catch (IOException | RuntimeException failure) {
                    first = record(first, "Cleaning up " + output, failure);
                }
            }
            if (first != null) {
                throw first;
            }
        }

        private static IOException record(IOException first, String action, Exception cause) {
            var failure = new IOException(action, cause);
            if (first == null) {
                return failure;
            }
            first.addSuppressed(failure);
            return first;
        }
    }

    private static void print(String mode, int processes, int count, boolean restart) throws Exception {
        var trial = investigate(mode, processes, count, restart);
        System.out.printf("%s %s: %s repeated=%d children=%s%s%n", mode, restart ? "restart" : "parallel",
                trial.counts(), trial.counts().repeats(), trial.children(),
                mode.equals("composite-overlap") ? " encoded PID=1234 and thread=21 (simulated)" : "");
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 4 && args[0].equals("--child")) {
            int count = Integer.parseInt(args[2]);
            int index = Integer.parseInt(args[3]);
            validate(args[1], index + 1, count);
            writeIds(args[1], count, index);
            return;
        }
        if (args.length == 0) {
            for (String mode : List.of("counter", "fixed-time", "fixed-thread", "same-node", "distinct-nodes",
                    "composite-random", "composite-counter", "composite-seeded-time",
                    "composite-seeded-process", "composite-seeded-full", "composite-overlap")) {
                print(mode, 2, 100, false);
            }
            for (String mode : List.of("counter", "composite-seeded-time", "composite-overlap", "same-node")) {
                print(mode, 2, 100, true);
            }
            return;
        }
        if (args.length != 4 || !(args[3].equals("parallel") || args[3].equals("restart"))) {
            throw new IllegalArgumentException("Usage: mode processes ids-per-process parallel|restart");
        }
        print(args[0], Integer.parseInt(args[1]), Integer.parseInt(args[2]), args[3].equals("restart"));
    }
}
