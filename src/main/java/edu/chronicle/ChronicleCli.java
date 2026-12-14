package edu.chronicle;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public final class ChronicleCli {
    private ChronicleCli() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | IllegalArgumentException | DateTimeException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException(
                    "Usage: add <text> | list [--limit N] | search <YYYY-MM-DD> (UTC journal)");
        }

        Path path = Path.of(System.getProperty("chronicle.file", "journal.txt"));
        Journal journal = new Journal(path, Clock.systemUTC());

        switch (args[0]) {
            case "add":
                if (args.length < 2) {
                    throw new IllegalArgumentException("add requires text.");
                }
                journal.add(String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                System.out.println("Entry added.");
                break;

            case "list": {
                if (args.length == 1) {
                    journal.list().forEach(System.out::println);
                    break;
                }
                if (args.length != 3 || !"--limit".equals(args[1])) {
                    throw new IllegalArgumentException("Usage: list [--limit N]");
                }

                BigInteger limit;
                try {
                    limit = new BigInteger(args[2]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("--limit requires a positive integer.");
                }
                if (limit.signum() <= 0) {
                    throw new IllegalArgumentException("--limit requires a positive integer.");
                }

                List<String> entries = journal.list();
                int count = limit.min(BigInteger.valueOf(entries.size())).intValueExact();
                entries.subList(entries.size() - count, entries.size())
                        .forEach(System.out::println);
                break;
            }

            case "search":
                if (args.length != 2) {
                    throw new IllegalArgumentException("search requires one ISO date.");
                }
                journal.search(LocalDate.parse(args[1])).forEach(System.out::println);
                break;

            default:
                throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }
}