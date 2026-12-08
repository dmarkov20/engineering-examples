package examples.uniqueid;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class CompositeIdsTest {
    @ParameterizedTest
    @CsvSource({
            "Identical fields,1,1,1,1",
            "Different PID,1,2,2,2",
            "Different thread,1,1,2,2",
            "Different random,2,2,2,1",
            "Different time,2,2,2,2",
            "Clock rollback,2,2,2,3",
            "Restart (simulated PID reuse),1,1,1,1",
            "Two hosts (simulated),1,1,1,1",
            "One shared counter,1,1,1,2",
            "Two independent counters,1,1,1,1"
    })
    void distinctCounts(String name, long time, long pid, long thread, long counter) {
        var scenario = CompositeExperiment.scenarios().stream().filter(s -> s.name().equals(name))
                .findFirst().orElseThrow();
        assertArrayEquals(new long[]{time, pid, thread, counter}, scenario.distinct());
    }

    @Test
    void compositeFieldsPreserveTheirBoundaries() {
        assertEquals("1-ffffffffffffffff", CompositeIds.timeRandom(1, -1));
        assertEquals("1-23-ff", CompositeIds.processRandom(1, 23, 255));
        assertEquals("1-23-4-ff", CompositeIds.fullRandom(1, 23, 4, 255));
        assertNotEquals(CompositeIds.fullRandom(1, 23, 4, 255), CompositeIds.fullRandom(12, 3, 4, 255));
        assertEquals("1-23-4-18446744073709551615", CompositeIds.fullCounter(1, 23, 4, -1));
        assertTrue(CompositeIds.nextId().matches("[0-9]+-[0-9]+-[0-9]+-[0-9a-f]{1,16}"));
    }

    @Test
    void allRuntimeFormatsUseTheExpectedFields() {
        String pid = Long.toString(ProcessHandle.current().pid());
        String tid = Long.toString(Thread.currentThread().threadId());
        String random = "[0-9a-f]{1,16}";
        String prefix = "[0-9]+-" + pid + "-" + tid + "-";
        assertTrue(CompositeIds.nextTimeRandom().matches("[0-9]+-" + random));
        assertTrue(CompositeIds.nextProcessRandom().matches("[0-9]+-" + pid + "-" + random));
        for (String value : List.of(CompositeIds.nextFullRandom(), CompositeIds.nextId())) {
            assertTrue(value.matches(prefix + random), value);
        }
        assertTrue(CompositeIds.nextFullCounter().matches(prefix + "[0-9]+"));
    }
}
