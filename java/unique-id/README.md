# Unique identifier generation in Java

Which field keeps two otherwise identical IDs apart? These examples change a timestamp, PID, thread ID, random suffix or sequence independently, then repeat the experiment in separate JVMs. The examples cover Snowflake, UUIDv3/v4/v7, ULID and TSID. The [comparison tables](docs/identifier-comparison.md) cover representation, scope, concurrency, restart behaviour, ordering and predictability.

## Quick start

From the repository root:

```sh
java/unique-id/examples.sh list
java/unique-id/examples.sh run composite-experiment
java/unique-id/examples.sh run processes composite-seeded-time 2 100 parallel
```

Set `JAVA_HOME` to a JDK, or put its `java` on `PATH`. Core examples compile with `javac --release 21` into a temporary directory and have no external dependencies. JDK 26 adds `UUID.ofEpochMillis`. Earlier supported JDKs print an explicit skip for the standard v7 example. The library version runs on JDK 21. The core and library suites passed on JDKs 21, 25, 26, 27 and 28 EA. The standard v7 suite passed on 26, 27 and 28 EA.

Maven 3.9.x is needed for the three library examples, tests and JMH. Put `mvn` on `PATH` or use the existing repository-local `.toolchains/maven` when present. Maven downloads dependencies on first use. The following commands run from `java/unique-id`.

## Examples and correctness tests

```sh
./examples.sh run all
./examples.sh test all
./examples.sh test core
./examples.sh test libraries
./examples.sh test uuid7
```

Use `mvn clean verify` for a direct reactor build. On JDK 26 and later the reactor includes the release-26 module. Benchmarks are opt-in. The [technical validation report](results/validation.md) lists exact JDK builds, test counts and experimental results.

| Run target | Experiment |
| --- | --- |
| `timestamp`, `thread` | Read live and fixed clocks. Compare platform and virtual workers. |
| `counter` | Compare shared and independent counters and cross the signed boundary. |
| `composite`, `composite-experiment` | Generate four runtime variants or hold fields fixed to reproduce collisions. |
| `random`, `probability` | Generate 32/64/128-bit values, calculate birthday estimates and count seeded repeats and colliding pairs. |
| `hash`, `snowflake` | Observe an 8-bit digest collision. Pack and decode a 64-bit time/node/sequence value. |
| `uuid`, `uuid7` | Generate name-based v3 and random v4, inspect v7 milliseconds and rollback. |
| `libraries`, `processes` | Run the three external generators or compare child JVM outputs. |

### Composite identifiers

```sh
./examples.sh run composite
./examples.sh run composite time-random
./examples.sh run composite process-random
./examples.sh run composite full-random
./examples.sh run composite full-counter
./examples.sh run composite lengths
./examples.sh run composite-experiment
```

The suffix is unsigned hexadecimal for the random variants and unsigned decimal for the counter. The lengths command samples 1,000 ASCII strings per variant in one JVM. The controlled experiment prints distinct counts derived from the generated strings. It changes one field at a time, rolls a clock back, compares shared with independent sequences, and models a restart or a second host replaying the same metadata and seed. [Implementation](core/src/main/java/examples/uniqueid/CompositeIds.java) · [Dedicated tests](core/src/test/java/examples/uniqueid/CompositeIdsTest.java) · [Captured output](results/jdk26-revision2/experiments.txt)

### Independent JVMs

```sh
./examples.sh run processes composite-seeded-time 2 100 parallel
./examples.sh run processes composite-seeded-process 2 100 parallel
./examples.sh run processes composite-seeded-full 2 100 parallel
./examples.sh run processes composite-overlap 2 100 restart
./examples.sh run processes counter 2 100 restart
./examples.sh run processes same-node 2 100 restart
```

Arguments are generator, JVM count, IDs per JVM and launch mode. `parallel` launches all children before joining. `restart` waits for one child to exit before launching the next. Each child reports its PID and thread ID separately from its IDs. The parent checks the PID against `Process.pid()`, verifies exit status and line count, and counts actual strings. A child has a 15-second execution deadline. On failure the parent signals remaining children and waits before unlinking their files. If cleanup also fails, the experiment exception stays primary. The cleanup exception identifies the failed operation and carries any later cleanup failures as suppressed exceptions.

| Mode | Inputs |
| --- | --- |
| `counter`, `fixed-time`, `live-time`, `fixed-thread`, `uuid` | Counter, fixed/actual millisecond, fixed millisecond plus actual thread, or random UUID |
| `same-node`, `distinct-nodes` | One fixed Snowflake bucket, reused or distinct assigned nodes |
| `composite-random`, `composite-counter` | Real clock, PID, thread and random value or JVM-local counter |
| `composite-seeded-time` | Fixed time, each child starts a new `Random(42)` |
| `composite-seeded-process`, `composite-seeded-full` | Same controlled stream, with actual PID or actual PID and thread |
| `composite-overlap` | Fixed time, simulated PID 1234 and thread 21, repeated seed in independent JVMs |

The parent streams child files and keeps distinct IDs in memory. Trials are bounded to 1–16 JVMs and 1–100,000 IDs per JVM (4,096 in the fixed Snowflake bucket). The default experiment uses two children and 100 requests each. A local trial cannot establish cross-host entropy, PID ownership, durable counters or database performance.

## Library selection

| Maven coordinate | Licence | Use in these examples |
| --- | --- | --- |
| `com.fasterxml.uuid:java-uuid-generator:5.2.0` | Apache 2.0 | The epoch-random factory returns standard UUIDv7 objects on JDK 21 with a fresh suffix on each call. [Release history](https://github.com/cowtowncoder/java-uuid-generator/blob/main/release-notes/VERSION) · [Central](https://repo.maven.apache.org/maven2/com/fasterxml/uuid/java-uuid-generator/maven-metadata.xml) |
| `com.github.f4b6a3:ulid-creator:5.2.4` | MIT | Plain and monotonic factories with a controllable clock. [Project](https://github.com/f4b6a3/ulid-creator) · [Central](https://repo.maven.apache.org/maven2/com/github/f4b6a3/ulid-creator/maven-metadata.xml) |
| `com.github.f4b6a3:tsid-creator:5.2.6` | MIT | Explicit node, clock and counter configuration. Its maintainer describes the project as being in maintenance mode. [Project](https://github.com/f4b6a3/tsid-creator) · [Central](https://repo.maven.apache.org/maven2/com/github/f4b6a3/tsid-creator/maven-metadata.xml) |

All three published POMs target Java 8. This project's baseline is Java 21. Only the [library module](libraries/pom.xml) declares these dependencies.

## Benchmarks

```sh
./examples.sh benchmark quick
./examples.sh benchmark sample
./examples.sh benchmark full composite 1,4,8
./examples.sh benchmark full scalability 1,2,4,8
./examples.sh benchmark full libraries 1,4,8
./examples.sh benchmark full formatting 1
```

Syntax is `benchmark [quick|sample|full] [group] [comma-separated workers]`. Optional groups are `all`, `composite`, `uuid`, `random`, `libraries`, `formatting` and `scalability`. Worker counts can be any non-repeating selection from 1, 2, 4 and 8. Quick defaults to four smoke benchmarks at 1 and 4 workers. Sample and full default to the whole available suite at all four worker counts. A full run without a group is substantially longer than one of the focused commands above.

| Mode | Forks | Warm-up / measured per fork | Intended use |
| --- | ---: | --- | --- |
| Quick | 2 | 1 × 200 ms / 2 × 200 ms | Check execution |
| Sample | 2 | 1 × 200 ms / 2 × 200 ms | Preliminary comparisons |
| Full | 3 | 5 × 1 s / 5 × 1 s | Review means and error intervals |

Each run uses JMH 1.37, `-prof gc`, `-Xms256m -Xmx256m` and an independent ignored directory under `out/jmh/`. Each environment file records the exact command, CPU, OS, JVM, settings and date. The CSVs include each primary score, normalized allocation and the reported 99.9% errors. The [full benchmark tables](results/jdk26-revision2/summary.md) link directly to the raw CSVs. The [short JDK 26 sample](results/jdk26-sample/) used 200 ms iterations and is preliminary.

The preliminary CSVs label the full random composite `compositeText`. The current benchmark calls it `fullRandomText`. The composite group measures four final strings and UUIDv4 text in throughput and average-time modes. Scalability measures aggregate throughput for one shared counter, shared Random, thread-local random and one SplittableRandom per worker. The libraries group measures average time for UUID/ULID objects, a TSID unwrapped to long, and complete strings. UUIDv4 text comes from the composite group. `uuid` and `random` support independent investigations in both modes. Formatting measures only the conversion of existing objects. Each worker cycles through 256 inputs prepared before measurement. OpenJDK 26's UUID formatter and the two pinned Base32 implementations construct text on each call.

JUG uses a shared epoch-random generator and a locked random draw. The ordinary ULID facade delegates to a shared factory. TSID uses a single explicitly configured, locked factory with node 7. The test benchmark for secure 128-bit values uses one shared SecureRandom. Snowflake's synthetic clock advances once every 4,096 calls inside the generator lock. Its measured throughput describes encoding and state updates. Real-time capacity is still 4,096 IDs/node/ms.

To regenerate the public benchmark tables and the two data figures, run `python3 docs/render-results.py` with Python 3. It reads the recorded CSVs. To use fresh measurements, copy each focused full run's CSVs and environment file to its own group directory in a separate working copy first. Preserve the recorded campaign for comparison.

```sh
python3 docs/render-results.py
```

## Related article

*How Unique Is a Unique ID? Exploring Identifier Generation in Java* is forthcoming on [Engineering Notes](https://dmarkov20.github.io/). The [recorded results](results/), [technical diagrams](docs/assets/) and [validation report](results/validation.md) accompany the investigation.
