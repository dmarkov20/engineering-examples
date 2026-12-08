package examples.uniqueid;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ProcessCleanupTest {
    @TempDir
    Path directory;

    private Path nonEmptyDirectory(String name) throws IOException {
        Path output = Files.createDirectory(directory.resolve(name));
        Files.createFile(output.resolve("entry"));
        return output;
    }

    @Test
    void successfulExperimentDeletesOutput() throws IOException {
        Path output = Files.createFile(directory.resolve("output"));
        try (var resources = new ProcessExperiment.ChildResources()) {
            resources.outputs.add(output);
        }
        assertFalse(Files.exists(output));
    }

    @Test
    void experimentFailureSurvivesSuccessfulCleanup() throws IOException {
        var primary = new IllegalStateException("Child timed out");
        Path output = Files.createFile(directory.resolve("output"));
        var actual = assertThrows(IllegalStateException.class, () -> {
            try (var resources = new ProcessExperiment.ChildResources()) {
                resources.outputs.add(output);
                throw primary;
            }
        });
        assertSame(primary, actual);
        assertEquals(0, actual.getSuppressed().length);
        assertFalse(Files.exists(output));
    }

    @Test
    void successfulExperimentReportsCleanupFailure() throws IOException {
        Path blocked = nonEmptyDirectory("blocked");
        var failure = assertThrows(IOException.class, () -> {
            try (var resources = new ProcessExperiment.ChildResources()) {
                resources.outputs.add(blocked);
            }
        });
        assertTrue(failure.getMessage().contains(blocked.toString()));
        assertInstanceOf(IOException.class, failure.getCause());
    }

    @Test
    void cleanupFailureIsSuppressedOnInterruptedExperiment() throws IOException {
        var primary = new InterruptedException("Interrupted waiting for child");
        Path blocked = nonEmptyDirectory("blocked");
        var actual = assertThrows(InterruptedException.class, () -> {
            try (var resources = new ProcessExperiment.ChildResources()) {
                resources.outputs.add(blocked);
                throw primary;
            }
        });
        assertSame(primary, actual);
        assertEquals(1, actual.getSuppressed().length);
        assertInstanceOf(IOException.class, actual.getSuppressed()[0]);
        assertTrue(actual.getSuppressed()[0].getMessage().contains(blocked.toString()));
    }

    @Test
    void reportsBothFailuresAndCleansRemainingOutput() throws IOException {
        Path first = nonEmptyDirectory("first");
        Path second = nonEmptyDirectory("second");
        Path last = Files.createFile(directory.resolve("last"));
        var failure = assertThrows(IOException.class, () -> {
            try (var resources = new ProcessExperiment.ChildResources()) {
                resources.outputs.add(first);
                resources.outputs.add(second);
                resources.outputs.add(last);
            }
        });
        assertTrue(failure.getMessage().contains(first.toString()));
        assertEquals(1, failure.getSuppressed().length);
        assertTrue(failure.getSuppressed()[0].getMessage().contains(second.toString()));
        assertFalse(Files.exists(last));
    }
}
