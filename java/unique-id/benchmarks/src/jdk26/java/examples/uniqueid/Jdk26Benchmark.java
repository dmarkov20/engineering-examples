package examples.uniqueid;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;

@BenchmarkMode({Mode.Throughput, Mode.AverageTime})
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(2)
@Warmup(iterations = 3)
@Measurement(iterations = 5)
public class Jdk26Benchmark {
    @Benchmark
    public UUID jdkUuid7() {
        return UUID.ofEpochMillis(System.currentTimeMillis());
    }

    @Benchmark
    public String jdkUuid7Text() {
        return UUID.ofEpochMillis(System.currentTimeMillis()).toString();
    }
}
