#!/bin/sh
set -eu

examples='timestamp thread counter composite composite-experiment random probability hash snowflake uuid uuid7 libraries processes'
usage() {
    cat <<'HELP'
Usage: examples.sh list
       examples.sh run [all|timestamp|thread|counter|composite|composite-experiment|random|probability|hash|snowflake|uuid|uuid7|libraries|processes]
       examples.sh run probability [curve]
       examples.sh run composite [time-random|process-random|full-random|full-counter|lengths]
       examples.sh run processes MODE JVM_COUNT IDS_PER_JVM parallel|restart
       examples.sh test [all|core|libraries|uuid7]
       examples.sh benchmark [quick|sample|full] [all|composite|uuid|random|libraries|formatting|scalability] [1,2,4,8]
Process modes: counter fixed-time live-time fixed-thread same-node distinct-nodes uuid
               composite-random composite-counter composite-seeded-time composite-seeded-process
               composite-seeded-full composite-overlap (simulated PID and thread)
HELP
}

bad_args() { usage >&2; exit 2; }
fail() { echo "$*" >&2; exit 1; }

action=${1-}
case "$action" in
    list) [ "$#" -eq 1 ] || bad_args; printf '%s\n' $examples; exit ;;
    -h|--help) usage; exit ;;
    run|test|benchmark) shift ;;
    *) bad_args ;;
esac
default=all
if [ "$action" = benchmark ]; then default=quick; fi
target=${1-$default}
if [ "$#" -gt 0 ]; then shift; fi
case "$action/$target" in
    run/processes)
        if [ "$#" -ne 0 ]; then
            [ "$#" -eq 4 ] || bad_args
            case "$1" in counter|fixed-time|live-time|fixed-thread|same-node|distinct-nodes|uuid|composite-random|composite-counter|composite-seeded-time|composite-seeded-process|composite-seeded-full|composite-overlap) ;; *) bad_args ;; esac
            case "$4" in parallel|restart) ;; *) bad_args ;; esac
        fi ;;
    run/probability)
        [ "$#" -le 1 ] || bad_args
        [ "$#" -eq 0 ] || [ "$1" = curve ] || bad_args ;;
    run/composite)
        [ "$#" -le 1 ] || bad_args
        case ${1-time-random} in time-random|process-random|full-random|full-counter|lengths) ;; *) bad_args ;; esac ;;
    benchmark/quick|benchmark/sample|benchmark/full)
        [ "$#" -le 2 ] || bad_args
        group=${1-all}
        case "$group" in all|composite|uuid|random|libraries|formatting|scalability) ;; *) bad_args ;; esac
        selection=${2-}
        if [ "$#" -eq 2 ]; then
            case "$selection" in ''|,*|*,|*,,*|*[!1248,]*) bad_args ;; esac
            seen=' '
            for n in $(echo "$selection" | tr ',' ' '); do
                case "$n" in 1|2|4|8) ;; *) bad_args ;; esac
                case "$seen" in *" $n "*) bad_args ;; esac
                seen="$seen$n "
            done
        fi ;;
    run/all|test/all|test/core|test/libraries|test/uuid7)
        [ "$#" -eq 0 ] || bad_args ;;
    run/timestamp|run/thread|run/counter|run/composite-experiment|run/random|run/hash|run/snowflake|run/uuid|run/uuid7|run/libraries)
        [ "$#" -eq 0 ] || bad_args ;;
    *) bad_args ;;
esac

CDPATH= cd "$(dirname "$0")"
if [ -z "${JAVA_HOME-}" ]; then
    JAVA_HOME=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.home = //p')
fi
[ -x "$JAVA_HOME/bin/java" ] && [ -x "$JAVA_HOME/bin/javac" ] || fail "Set JAVA_HOME to a JDK with java and javac."
PATH="$JAVA_HOME/bin:$PATH"
export JAVA_HOME PATH
version=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.specification.version = //p')
case "$version" in ''|*[!0-9]*) fail "Requires JDK 21 or later (found $version)." ;; esac
[ "$version" -ge 21 ] || fail "Requires JDK 21 or later (found $version)."
maven=mvn
if ! command -v mvn >/dev/null 2>&1 && [ -x ../../.toolchains/maven/bin/mvn ]; then
    maven=../../.toolchains/maven/bin/mvn
fi
build() {
    if ! command -v "$maven" >/dev/null 2>&1; then
        echo "Put Maven 3.9.x on PATH for this command." >&2
        return 1
    fi
    "$maven" -B -ntp "$@"
}
skip_uuid7() {
    echo "Skipping standard UUIDv7 on JDK $version. UUID.ofEpochMillis needs JDK 26 or later." >&2
}

if [ "$action" = test ]; then
    if [ "$version" -lt 26 ]; then
        case "$target" in all|uuid7) skip_uuid7 ;; esac
        [ "$target" != uuid7 ] || exit 0
    fi
    case "$target" in
        all) build clean test ;;
        uuid7) build -pl jdk26 clean test ;;
        *) build -pl "$target" clean test ;;
    esac
    exit
fi

if [ "$action" = benchmark ]; then
    [ "$version" -ge 26 ] || skip_uuid7
    build -Pbenchmarks -pl benchmarks -am -DskipTests clean package
    mkdir -p out/jmh
    output=$(mktemp -d "out/jmh/$target-$group.XXXXXXXX")
    modes=thrpt,avgt
    filter='.*'
    case "$group" in
        composite) filter='(timeRandomText|processRandomText|fullRandomText|fullCounterText|uuid4Text)' ;;
        uuid) filter='(uuid4|uuid4Text|jdkUuid7|jdkUuid7Text|jugUuid7|jugUuid7Text)' ;;
        random) filter='(sharedRandom64|threadLocal64|split64|secure128)' ;;
        libraries) filter='(uuid4|jdkUuid7|jugUuid7|ulid|tsidLong|jdkUuid7Text|jugUuid7Text|ulidText|tsidText)'; modes=avgt ;;
        formatting) filter='(formatUuid|formatUlid|formatTsid)'; modes=avgt ;;
        scalability) filter='(counter|sharedRandom64|threadLocal64|split64)'; modes=thrpt ;;
    esac
    case "$target" in
        quick)
            threads='1 4'
            if [ "$group" = all ]; then filter='(counter|fullRandomText|uuid4|jugUuid7)'; modes=avgt; fi
            set -- -f 2 -wi 1 -w 200ms -i 2 -r 200ms ;;
        sample) threads='1 2 4 8'; set -- -f 2 -wi 1 -w 200ms -i 2 -r 200ms ;;
        full) threads='1 2 4 8'; set -- -f 3 -wi 5 -w 1s -i 5 -r 1s ;;
    esac
    if [ -n "$selection" ]; then threads=$(echo "$selection" | tr ',' ' '); fi
    set -- ".*\.$filter$" -bm "$modes" "$@"
    {
        date -u '+UTC %Y-%m-%dT%H:%M:%SZ'
        echo "Command: ./examples.sh benchmark $target $group $(echo "$threads" | tr ' ' ',')"
        uname -smr
        if command -v sw_vers >/dev/null; then sw_vers; fi
        if [ "$(uname -s)" = Darwin ]; then
            sysctl machdep.cpu.brand_string hw.logicalcpu hw.perflevel0.logicalcpu hw.perflevel1.logicalcpu || true
            pmset -g batt | head -1
            pmset -g | awk '/lowpowermode|powermode/ {print}'
        fi
        if command -v lscpu >/dev/null; then lscpu; fi
        java -version 2>&1
        java -XshowSettings:system -version 2>&1 | sed -n '/Effective CPU Count/p'
        java -XshowSettings:properties -version 2>&1 | sed -n '/java.vendor =/p'
        printf 'JMH 1.37, threads %s, options %s\n' "$threads" "$*"
        echo 'Fork options: -Xms256m -Xmx256m; profiler: gc; time unit: us'
    } > "$output/environment.txt"
    for workers in $threads; do
        java -jar benchmarks/target/benchmarks.jar "$@" -t "$workers" -tu us -prof gc -foe true \
            -jvmArgs '-Xms256m -Xmx256m' -rf csv -rff "$output/t$workers.csv"
    done
    echo "Benchmark results: $output"
    exit
fi

work=$(mktemp -d "${TMPDIR:-/tmp}/unique-id-run.XXXXXXXX")
trap 'rm -rf "$work"' 0
trap 'exit 1' HUP INT TERM
run_one() {
    name=$1
    shift
    case "$name" in
        libraries) build -q -f libraries/pom.xml -Dexec.mainClass=examples.uniqueid.LibraryIds compile exec:java; return ;;
        uuid7)
            if [ "$version" -lt 26 ]; then skip_uuid7; return; fi
            javac --release 26 -d "$work" jdk26/src/main/java/examples/uniqueid/UuidV7.java || return 1
            main=UuidV7 ;;
        *)
            if [ ! -f "$work/examples/uniqueid/CounterIds.class" ]; then
                javac --release 21 -encoding UTF-8 -d "$work" core/src/main/java/examples/uniqueid/*.java || return 1
            fi
            case "$name" in
                timestamp) main=TimestampIds ;; thread) main=ThreadIds ;; counter) main=CounterIds ;;
                composite) main=CompositeIds ;; composite-experiment) main=CompositeExperiment ;; random) main=RandomIds ;; probability) main=CollisionProbability ;;
                hash) main=HashIds ;; snowflake) main=SnowflakeIds ;; uuid) main=UuidIds ;; processes) main=ProcessExperiment ;;
            esac ;;
    esac
    java -cp "$work" "examples.uniqueid.$main" "$@"
}

if [ "$target" = all ]; then
    result=0
    for name in $examples; do
        echo "== $name =="
        run_one "$name" || result=1
    done
    exit "$result"
fi
run_one "$target" "$@"
