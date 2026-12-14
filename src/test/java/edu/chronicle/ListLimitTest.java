package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ListLimitTest {
    @TempDir Path directory;

    @Test
    void printsLastEntriesInOrderAndLeavesFilesUnchanged() throws Exception {
        Path journal = directory.resolve("journal.txt");
        Path archive = directory.resolve("journal.txt.1");
        Files.write(journal, List.of("First", "Second", "Third"), StandardCharsets.UTF_8);
        Files.write(archive, List.of("Archived"), StandardCharsets.UTF_8);
        byte[] journalBytes = Files.readAllBytes(journal);
        byte[] archiveBytes = Files.readAllBytes(archive);

        assertEquals(List.of("Second", "Third"), run(journal, "list", "--limit", "2"));
        assertArrayEquals(journalBytes, Files.readAllBytes(journal));
        assertArrayEquals(archiveBytes, Files.readAllBytes(archive));
    }

    @Test
    void printsAllEntriesWhenLimitIsLarger() throws Exception {
        Path journal = directory.resolve("journal.txt");
        List<String> entries = List.of("First", "Second", "Third");
        Files.write(journal, entries, StandardCharsets.UTF_8);

        assertEquals(entries, run(journal, "list", "--limit", "5"));
        assertEquals(entries, run(journal, "list"));
    }

    @Test
    void printsNothingForEmptyOrMissingJournal() throws Exception {
        Path empty = Files.createFile(directory.resolve("empty.txt"));
        Path missing = directory.resolve("missing.txt");

        assertTrue(run(empty, "list", "--limit", "2").isEmpty());
        assertTrue(run(missing, "list", "--limit", "2").isEmpty());
        assertFalse(Files.exists(missing));
    }

    @Test
    void rejectsMissingOrInvalidLimits() {
        Path journal = directory.resolve("journal.txt");
        assertThrows(IllegalArgumentException.class, () -> run(journal, "list", "--limit"));
        for (String invalid : List.of("0", "-1", "abc", "1.5")) {
            assertThrows(IllegalArgumentException.class, () -> run(journal, "list", "--limit", invalid));
        }
    }

    private List<String> run(Path journal, String... args) throws Exception {
        String previousPath = System.getProperty("chronicle.file");
        PrintStream previousOut = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (PrintStream captured = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setProperty("chronicle.file", journal.toString());
            System.setOut(captured);
            ChronicleCli.run(args);
        } finally {
            System.setOut(previousOut);
            if (previousPath == null) {
                System.clearProperty("chronicle.file");
            } else {
                System.setProperty("chronicle.file", previousPath);
            }
        }

        return bytes.toString(StandardCharsets.UTF_8).lines().collect(Collectors.toList());
    }
}