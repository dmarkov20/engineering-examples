# Identifier comparison

These tables describe the generators in the [Java examples](../README.md). Binary size means the logical value or packed fields. Heap objects, strings and database indexes have separate costs.

| ID | Bytes / usual text | Uniqueness and distributed use | Java generation / typical use |
| --- | --- | --- | --- |
| Atomic counter | 8 / variable decimal, up to 20 signed | Deterministic over one shared sequence before wrap. Multiple writers need one allocator or disjoint ranges. | JDK / process-local tickets |
| Timestamp | 8 / currently 13 decimal digits for Unix ms | Same tick can repeat in one or many JVMs. | JDK / event time |
| Timestamp + thread | Two longs if packed / variable | Splits simultaneous threads in one JVM. Repeated calls on one thread still collide. | JDK / diagnostic label |
| Composite | Four 64-bit fields if packed / 35–38 characters in the full-random length sample | Random suffix per equal prefix, or one shared counter. Host-local metadata can overlap. | JDK / diagnostic correlation |
| Random | 4, 8 or 16 / 8, 16 or 32 fixed-width hex | Probabilistic across independent draws. Separate generators need independent state. | JDK / opaque IDs with an appropriate source and width |
| Snowflake example | 8 / 1–19 decimal digits | Deterministic per exclusive node and protected time window. Distributed writers coordinate node and restart state. | Custom JDK code / compact distributed keys |
| UUIDv3 | 16 / 36 | Deterministic namespace + name mapping, possible hash collisions. Writers agree on canonical inputs. | JDK / stable legacy name keys |
| UUIDv4 | 16 / 36 | Probabilistic across independent draws, no node registry. | JDK / general public identifiers |
| UUIDv5 | 16 / 36 | Deterministic namespace + name mapping using SHA-1, possible collisions. | Library or explicit construction / interoperable name keys |
| UUIDv7 | 16 / 36 | JDK uses 74 random bits per timestamp. Independent writers need no node assignment. | JDK 26+, JUG on 21 / time-grouped UUID keys |
| ULID | 16 / 26 Base32 | Plain factory draws 80 bits per tick. Monotonic state belongs to one factory. | ULID Creator / sortable text keys |
| TSID | 8 / 13 Base32 | One coordinated factory per node and protected time range for deterministic disjointness. Fresh counter seeds reduce overlap risk on restart. | TSID Creator / compact sortable keys |

| Generator | Thread safety here | Clock and ordering | Restart behaviour / predictability |
| --- | --- | --- | --- |
| Counter | One shared atomic update | Clock-free, strictly increasing in allocation order until signed overflow | Resets, next number easy to guess |
| Timestamp | Independent clock reads | Wall time, ties and rollback. `nanoTime` has only local elapsed-time meaning. | Readings can recur, easy to estimate |
| Timestamp + thread | Thread identity read per call | Time prefix, ties, variable-width decimal fields | Thread IDs may recur, reveals worker |
| Composite | Per-thread RNG or shared atomic counter | Time prefix, ties and rollback. Raw variable-width text has no general numeric ordering guarantee. | Metadata can recur. Predictable counter or non-cryptographic suffix. |
| Random | Shared `Random` and `SecureRandom` are safe. Split or confine other generators according to their contract. | Clock-free generation API, unordered | Reused seeds can replay. Only a suitable cryptographic source provides unpredictability. |
| Snowflake example | One synchronized generator per node | Wall time, increasing on successful allocations per node, no global issue order | State resets. Fields and adjacent sequence numbers are visible. |
| UUIDv3 / v5 | Independent calls with private digest state | Clock-free, unordered | Identical canonical input reproduces the ID. Known names can be tried. |
| UUIDv4 | Safe shared JDK factory | Clock-free generation API, unordered | Fresh secure draws, no sequence recovery. Random portion hard to predict. |
| JDK UUIDv7 | Safe JDK factory | Caller supplies wall time, sorted across distinct ticks, arbitrary within one tick | Fresh secure suffix. Reveals creation time. |
| ULID | Library factories serialize state where needed | Wall time, sorted across ticks. Monotonic variant increments locally within a tick. | Fresh factory loses its position. Timestamp visible, monotonic neighbours guessable. |
| TSID | Shared locked factory | Logical milliseconds, strictly increasing locally within the field range. Independent nodes lack a total generation order. | Previous high-water mark lost. Timestamp, node and adjacent counters are inferable. |

Time ordering in these rows assumes the intended representation and comparator. Systems can sort two IDs consistently even if their order bears little relation to the order in which the corresponding events reached the database.
