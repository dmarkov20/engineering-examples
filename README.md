# Engineering examples

Small software engineering examples for learning, experimentation, and
technical articles. Each example aims to be independently runnable,
reproducible, and clear enough to explain both the API and its limitations.

The repository covers software engineering across languages. Future topics
may include C/C++, concurrency, runtime internals, performance, and diagnostics.

## Available examples

- [JSON parsing in Java](java/json/) compares bundled Nashorn,
  standalone Nashorn, Jackson, Gson, Jakarta JSON-P with Parsson, and the
  JEP 540 Simple JSON API incubator. Shared fixtures and tests demonstrate
  navigation, errors, nulls, duplicate keys, and numeric conversions.
  [README](java/json/README.md) · [Article](https://dmarkov20.github.io/posts/json-parsing-in-java-from-nashorn-to-jep-540/)
- [ZIP and tar.gz archives in Java](java/archives/) shows how to
  create and extract a directory with the JDK ZIP APIs and Apache Commons
  Compress. The examples follow an executable script and a private config
  file from their source permissions through the archive to the unpacked files.
  [README](java/archives/README.md) · [Article](https://dmarkov20.github.io/posts/working-with-zip-and-tar-gz-archives-in-java/)
- [Unique identifier generation in Java](https://dmarkov20.github.io/posts/how-unique-is-a-unique-id/) compares clocks,
  counters, random IDs, Snowflake, UUIDs, ULIDs and TSIDs with reproducible
  collision experiments, a multi-JVM harness and JMH measurements. The article is forthcoming.
  [README](java/unique-id/README.md)

## Quick start

Run these commands from the repository root.

### Parse JSON with Jackson

Use JDK 17 or later and Maven 3.9.x.

```sh
java/json/examples.sh run jackson
java/json/examples.sh test jackson
```

The [JSON guide](java/json/README.md#run-from-the-repository-root) covers
all six examples, including the additional JDKs for
[bundled Nashorn](java/json/nashorn-jdk8/README.md) and
[JEP 540](java/json/jep540/README.md).

### Create and extract a ZIP with the JDK

Use JDK 21 or later. This example runs with `javac` and `java`.

```sh
java/archives/examples.sh run jdk-zip
java/archives/examples.sh test jdk-zip
```

With Maven 3.9.x installed, use `commons-zip` or `tar-gz` to try the Apache
examples, or `all` to run all three. The [archive guide](java/archives/README.md#run-the-examples)
includes the toolchain details and the measured permissions after extraction.

### Generate and compare unique identifiers

Use JDK 21 or later. These examples run with `javac` and `java` and have
no external dependencies.

```sh
java/unique-id/examples.sh run composite-experiment
java/unique-id/examples.sh run processes composite-seeded-time 2 100 parallel
```

The first command demonstrates how individual fields affect identifier
uniqueness. The second reproduces collisions across independent JVMs
using the same timestamp and random seed. The
[identifier generation guide](java/unique-id/README.md#quick-start) covers
additional generation strategies, automated tests, third-party libraries,
and JMH benchmarks.

## License

This repository is licensed under the [MIT License](LICENSE).
