package examples.uniqueid;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(30)
class ProcessExperimentTest {
    @Test
    void processesStartAtTheSameCounter() throws Exception {
        assertEquals(new ProcessExperiment.Result(200, 100), ProcessExperiment.run("counter", 2, 100, false));
    }

    @Test
    void restartingReplaysTheCounterAndSameNodeWindow() throws Exception {
        for (String mode : new String[]{"counter", "same-node"}) {
            assertEquals(new ProcessExperiment.Result(200, 100), ProcessExperiment.run(mode, 2, 100, true));
        }
    }

    @Test
    void fixedTimestampAndNodeAssignments() throws Exception {
        assertEquals(new ProcessExperiment.Result(200, 1), ProcessExperiment.run("fixed-time", 2, 100, false));
        assertEquals(new ProcessExperiment.Result(200, 100), ProcessExperiment.run("same-node", 2, 100, false));
        assertEquals(new ProcessExperiment.Result(200, 200), ProcessExperiment.run("distinct-nodes", 2, 100, false));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void seededSequencesReplayInSeparateJvms(boolean restart) throws Exception {
        for (String mode : new String[]{"composite-seeded-time", "composite-overlap"}) {
            var trial = ProcessExperiment.investigate(mode, 2, 100, restart);
            assertEquals(new ProcessExperiment.Result(200, 100), trial.counts());
            assertEquals(100, trial.counts().repeats());
            assertEquals(2, trial.children().size());
        }
    }

    @Test
    void actualPidsPartitionIdenticalRandomStreams() throws Exception {
        for (String mode : new String[]{"composite-seeded-process", "composite-seeded-full"}) {
            var trial = ProcessExperiment.investigate(mode, 2, 100, false);
            assertEquals(200, trial.counts().generated());
            var contexts = mode.equals("composite-seeded-process")
                    ? trial.children().stream().map(ProcessExperiment.Identity::pid)
                    : trial.children().stream();
            assertEquals(100 * contexts.distinct().count(), trial.counts().distinct());
        }
    }

    @Test
    void invalidModeAndOversizedRunsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ProcessExperiment.run("unknown", 2, 1, false));
        assertThrows(IllegalArgumentException.class, () -> ProcessExperiment.run("counter", 17, 1, false));
        assertThrows(IllegalArgumentException.class, () -> ProcessExperiment.run("same-node", 2, 4097, true));
    }
}
