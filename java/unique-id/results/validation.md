# Technical validation

The core examples target Java 21 and use only JDK APIs. The libraries module also targets Java 21. JDK 26 introduced `UUID.ofEpochMillis`, so the standard UUIDv7 module and its tests are enabled on JDK 26 and later.

## Tested JDKs

The following suites ran on macOS arm64 on 7 December 2026 using Maven 3.9.11 and JUnit Jupiter 5.13.4. The total counts **test invocations across runtimes**. Each JDK ran the same applicable tests.

| JDK and runtime build | Core | Libraries | Standard UUIDv7 | Passed |
| --- | ---: | ---: | ---: | ---: |
| Oracle JDK 21.0.12.1+1-LTS-4 | 49 | 5 | Inactive | 54 |
| Oracle JDK 25.0.5.0.3+1-LTS-2 | 49 | 5 | Inactive | 54 |
| OpenJDK 26+35-2893 (Oracle build) | 49 | 5 | 4 | 58 |
| Oracle JDK 27.0.1.1+4-22 | 49 | 5 | 4 | 58 |
| OpenJDK 28-ea+23-1886 (early access) | 49 | 5 | 4 | 58 |
| Total | 245 | 25 | 12 | **282** |

All active suites reported zero failures, errors and skipped invocations. Coverage includes shared and independent counters, concurrency and wraparound, seeded replay, clock rollback, node and sequence bounds, independent JVMs and their cleanup failures, native UUIDv7 fields and ordering, and the three library generators.

On 8 December 2026 a separate copy of the public tree ran all examples and all active suites with the same listed builds of JDK 21 (54 passed), 27 (58) and 28 EA (58). All 170 invocations passed with zero failures, errors or skips. A JDK 27 quick benchmark completed four workloads at each of one and four workers. These execution checks are separate from the five-JDK matrix above.

## Reproduce the experiments

From `java/unique-id`, select a JDK using `JAVA_HOME`. The composite command compiles the core examples with `javac --release 21` and runs without Maven. The full demo, test and benchmark commands require Maven 3.9.x.

```sh
./examples.sh list
./examples.sh run composite-experiment
./examples.sh run all
./examples.sh test all
./examples.sh run processes composite-seeded-time 2 100 parallel
./examples.sh run processes composite-seeded-process 2 100 parallel
./examples.sh run processes composite-overlap 2 100 restart
./examples.sh run processes same-node 2 100 restart
```

Ten thousand sequential calls observed two distinct millisecond timestamps on the sampled machine. A fixed clock returned one. In two child JVMs, 200 calls with a fixed millisecond and identical random seeds produced 100 distinct timestamp/random strings. Encoding the actual PIDs gave 200. Encoding the same simulated PID and thread in both children gave 100 again. Independent counters and a restarted Snowflake node in its previous millisecond also each produced 100 distinct IDs from 200 calls. These counts describe the stated inputs. Ordinary scheduling and generator seeds can give different observations. [Clock and counter output](jdk26-demo.txt) · [Controlled and independent JVM results](jdk26-revision2/experiments.txt)

## Benchmark evidence

For the focused measurements, JMH 1.37 ran on an Apple M5, macOS 26.6.2 arm64 and OpenJDK 26+35. Each full trial used a fixed 256 MiB fork heap, the GC profiler, three forks and five one-second iterations each for warm-up and measurement. The scalability group used 1, 2, 4 and 8 workers. Other groups used the counts shown below. The summary distinguishes average time (ns/op), aggregate throughput (million ops/s) and allocation (B/op), and reports the 99.9% score errors. [Tables and raw data](jdk26-revision2/summary.md) · [Composite environment](jdk26-revision2/composite/environment.txt) · [Scalability environment](jdk26-revision2/scalability/environment.txt)

```sh
./examples.sh benchmark quick
./examples.sh benchmark full composite 1,4,8
./examples.sh benchmark full scalability 1,2,4,8
./examples.sh benchmark full libraries 1,4,8
./examples.sh benchmark full formatting 1
python3 docs/render-results.py
```

The Python command regenerates the summary and two SVG charts from the recorded CSVs. The [JDK 21 smoke run](jdk21-quick/), [JDK 26 short sample](jdk26-sample/) and [focused campaign smoke run](jdk26-revision2/quick/) retain the shorter configurations for comparison. The [eight-worker repeat](jdk26-revision2/repeat-8/environment.txt) records the exact four-fork command for the three random composite variants.

## Limits of the results

The host had two core types and reported battery power with low-power mode disabled. CPU placement, frequency and other activity were uncontrolled. At four workers all three random composite throughput intervals measured above the counter-based composite. At eight workers the intervals overlapped. Repeating the three random variants with longer iterations did not resolve their ranking. These are measurements of complete string generation.

The Snowflake benchmark advances a simulated tick every 4,096 calls. Its score measures local state updates and encoding. Real-time capacity is 4,096 IDs per node per millisecond. Cross-host identity reuse was simulated on one machine. A deterministic distributed guarantee also requires exclusive nodes, a valid timestamp range and protection against replay after rollback, sequence exhaustion or restart. The random collision estimates assume independent uniform draws. Database insertion, multi-host deployments and Linux were outside the recorded trials.
