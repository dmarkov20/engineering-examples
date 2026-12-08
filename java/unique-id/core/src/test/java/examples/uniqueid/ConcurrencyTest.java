package examples.uniqueid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Supplier;

import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Timeout(15)
class ConcurrencyTest {
    private static <T> void check(ExecutorService pool, int workers, int perWorker,
                                  Supplier<T> generator, int expectedDistinct) throws Exception {
        var barrier = new CyclicBarrier(workers);
        var futures = new ArrayList<Future<List<T>>>();
        try (pool) {
            for (int w = 0; w < workers; w++) {
                futures.add(pool.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    List<T> values = new ArrayList<>(perWorker);
                    for (int i = 0; i < perWorker; i++) {
                        values.add(generator.get());
                    }
                    return values;
                }));
            }
            var distinct = new HashSet<T>();
            int generated = 0;
            for (var future : futures) {
                var values = future.get(5, TimeUnit.SECONDS);
                generated += values.size();
                distinct.addAll(values);
            }
            assertEquals(workers * perWorker, generated);
            assertEquals(expectedDistinct, distinct.size());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 4, 8, 16})
    void sharedCounter(int workers) throws Exception {
        check(Executors.newFixedThreadPool(workers), workers, 2000, CounterIds::nextId, workers * 2000);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 4, 8, 16})
    void sharedSnowflakeWithinOneTick(int workers) throws Exception {
        var ids = new SnowflakeIds(1, () -> SnowflakeIds.EPOCH);
        check(Executors.newFixedThreadPool(workers), workers, 256, ids::nextId, workers * 256);
    }

    @Test
    void timeAloneRepeatsAcrossThreads() throws Exception {
        var ids = new TimestampIds(() -> 1000);
        check(Executors.newFixedThreadPool(8), 8, 20, ids::nextId, 1);
    }

    @Test
    void addingThreadIdSeparatesSimultaneousWorkers() throws Exception {
        check(Executors.newFixedThreadPool(8), 8, 20, () -> ThreadIds.nextId(() -> 1000), 8);
        check(Executors.newVirtualThreadPerTaskExecutor(), 8, 20, () -> ThreadIds.nextId(() -> 1000), 8);
    }
}
