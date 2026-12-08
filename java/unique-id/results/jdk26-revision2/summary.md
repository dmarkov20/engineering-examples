# Focused OpenJDK 26 benchmark results

Means ± JMH's reported 99.9% error. Average time is ns/op, aggregate throughput is million ops/s. Allocation is normalized B/op from the same trial, rounded to bytes above 1 B/op. Allocation errors of at least half a byte are shown. The raw CSVs retain the unrounded scores, units and errors for each profiler measurement.

Three forks, five 1 s warm-up and five 1 s measurement iterations per fork, 256 MiB fixed heap, GC profiler. The environment file in each group records its exact command, date and machine configuration.

Raw files: [composite/t1.csv](composite/t1.csv), [composite/t4.csv](composite/t4.csv), [composite/t8.csv](composite/t8.csv), [scalability/t1.csv](scalability/t1.csv), [scalability/t2.csv](scalability/t2.csv), [scalability/t4.csv](scalability/t4.csv), [scalability/t8.csv](scalability/t8.csv), [libraries/t1.csv](libraries/t1.csv), [libraries/t4.csv](libraries/t4.csv), [libraries/t8.csv](libraries/t8.csv), [formatting/t1.csv](formatting/t1.csv).

## Complete composite strings and UUIDv4 text

| Operation | Workers | ns/op | B/op |
| --- | ---: | ---: | ---: |
| Time + random | 1 | 34.0 ± 0.67 | 148 |
| Time + random | 4 | 77.7 ± 7.1 | 148 |
| Time + random | 8 | 357 ± 90 | 148 |
| Time + PID + random | 1 | 37.0 ± 1.2 | 156 |
| Time + PID + random | 4 | 72.7 ± 4.8 | 156 |
| Time + PID + random | 8 | 332 ± 97 | 156 |
| Time + PID + thread + random | 1 | 42.3 ± 1.5 | 156 |
| Time + PID + thread + random | 4 | 69.1 ± 4.4 | 156 |
| Time + PID + thread + random | 8 | 370 ± 95 | 156 |
| Time + PID + thread + counter | 1 | 30.6 ± 0.32 | 104 |
| Time + PID + thread + counter | 4 | 167 ± 24 | 104 |
| Time + PID + thread + counter | 8 | 398 ± 26 | 104 ± 0.61 |
| UUIDv4 text | 1 | 98.7 ± 0.98 | 187 ± 17 |
| UUIDv4 text | 4 | 1,032 ± 69 | 176 |
| UUIDv4 text | 8 | 2,245 ± 390 | 187 ± 17 |

| Operation | Workers | M ops/s | B/op |
| --- | ---: | ---: | ---: |
| Time + random | 1 | 29.3 ± 0.69 | 148 |
| Time + random | 4 | 58.8 ± 4.7 | 148 |
| Time + random | 8 | 18.2 ± 7.2 | 148 |
| Time + PID + random | 1 | 26.2 ± 1.4 | 156 |
| Time + PID + random | 4 | 57.7 ± 6.2 | 156 |
| Time + PID + random | 8 | 17.8 ± 8.0 | 156 |
| Time + PID + thread + random | 1 | 23.6 ± 1.1 | 156 |
| Time + PID + thread + random | 4 | 56.9 ± 8.1 | 156 |
| Time + PID + thread + random | 8 | 18.7 ± 8.7 | 156 |
| Time + PID + thread + counter | 1 | 32.3 ± 1.3 | 104 |
| Time + PID + thread + counter | 4 | 26.9 ± 3.2 | 104 |
| Time + PID + thread + counter | 8 | 17.0 ± 2.2 | 102 ± 3.0 |
| UUIDv4 text | 1 | 10.1 ± 0.21 | 176 |
| UUIDv4 text | 4 | 3.67 ± 0.20 | 197 ± 17 |
| UUIDv4 text | 8 | 3.57 ± 0.24 | 208 |

## Shared and per-thread numeric generation

| Operation | Workers | M ops/s | B/op |
| --- | ---: | ---: | ---: |
| AtomicLong | 1 | 612 ± 7.8 | <0.01 |
| AtomicLong | 2 | 157 ± 5.2 | <0.01 |
| AtomicLong | 4 | 98 ± 16 | <0.01 |
| AtomicLong | 8 | 45.2 ± 5.6 | <0.01 |
| Shared Random | 1 | 92.8 ± 1.1 | <0.01 |
| Shared Random | 2 | 15.4 ± 1.0 | <0.01 |
| Shared Random | 4 | 7.92 ± 0.30 | <0.01 |
| Shared Random | 8 | 2.2 ± 1.0 | <0.01 |
| ThreadLocalRandom | 1 | 467 ± 4.3 | <0.01 |
| ThreadLocalRandom | 2 | 865 ± 140 | <0.01 |
| ThreadLocalRandom | 4 | 1,745 ± 40 | <0.01 |
| ThreadLocalRandom | 8 | 3,022 ± 80 | <0.01 |
| Per-thread SplittableRandom | 1 | 1,392 ± 37 | <0.01 |
| Per-thread SplittableRandom | 2 | 2,623 ± 32 | <0.01 |
| Per-thread SplittableRandom | 4 | 4,604 ± 210 | <0.01 |
| Per-thread SplittableRandom | 8 | 5,970 ± 220 | <0.01 |

## UUID and ULID objects

| Operation | Workers | ns/op | B/op |
| --- | ---: | ---: | ---: |
| UUIDv4 | 1 | 95.0 ± 3.7 | 128 |
| UUIDv4 | 4 | 1,093 ± 64 | 128 |
| UUIDv4 | 8 | 2,234 ± 190 | 128 |
| JDK UUIDv7 | 1 | 105 ± 1.0 | 128 |
| JDK UUIDv7 | 4 | 1,005 ± 16 | 128 |
| JDK UUIDv7 | 8 | 2,039 ± 41 | 128 |
| JUG UUIDv7 | 1 | 82.9 ± 0.14 | 84 |
| JUG UUIDv7 | 4 | 639 ± 10 | 84 |
| JUG UUIDv7 | 8 | 1,218 ± 22 | 84 |
| ULID | 1 | 95.0 ± 9.8 | 116 |
| ULID | 4 | 667 ± 17 | 117 |
| ULID | 8 | 1,269 ± 12 | 117 |

## TSID as a primitive long

| Operation | Workers | ns/op | B/op |
| --- | ---: | ---: | ---: |
| TSID as long | 1 | 16.2 ± 0.21 | <0.01 |
| TSID as long | 4 | 110 ± 13 | 0.22 |
| TSID as long | 8 | 214 ± 16 | 0.23 |

## Complete library and JDK v7 strings

| Operation | Workers | ns/op | B/op |
| --- | ---: | ---: | ---: |
| JDK UUIDv7 text | 1 | 112 ± 0.91 | 187 ± 17 |
| JDK UUIDv7 text | 4 | 999 ± 13 | 187 ± 17 |
| JDK UUIDv7 text | 8 | 2,140 ± 28 | 197 ± 17 |
| JUG UUIDv7 text | 1 | 88.5 ± 2.3 | 132 |
| JUG UUIDv7 text | 4 | 659 ± 14 | 132 |
| JUG UUIDv7 text | 8 | 1,264 ± 12 | 132 |
| ULID text | 1 | 123 ± 20 | 260 |
| ULID text | 4 | 761 ± 15 | 261 |
| ULID text | 8 | 1,465 ± 9.2 | 261 |
| TSID text | 1 | 25.4 ± 0.29 | 104 |
| TSID text | 4 | 155 ± 2.3 | 104 |
| TSID text | 8 | 324 ± 32 | 104 |

## Formatting pre-generated values

| Operation | Workers | ns/op | B/op |
| --- | ---: | ---: | ---: |
| Format UUID | 1 | 5.73 ± 0.018 | 80 |
| Format ULID | 1 | 12.6 ± 0.20 | 144 |
| Format TSID | 1 | 9.44 ± 0.17 | 104 |

## Longer repeat of the eight-worker random composites

The three original intervals overlapped. All three methods were repeated together using four forks, five 1 s warm-ups and six 2 s measurements per fork. Both runs are retained. The second run occurred later on the same host. [Repeat CSV](repeat-8/t8.csv) · [Environment](repeat-8/environment.txt).

| Complete string | First run, M ops/s | Repeat, M ops/s |
| --- | ---: | ---: |
| Time + PID + thread + random | 18.7 ± 8.7 | 23.0 ± 9.0 |
| Time + PID + random | 17.8 ± 8.0 | 16.4 ± 5.3 |
| Time + random | 18.2 ± 7.2 | 21.1 ± 9.3 |
