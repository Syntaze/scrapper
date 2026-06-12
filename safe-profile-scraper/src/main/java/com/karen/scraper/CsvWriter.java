package com.karen.scraper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

public class CsvWriter {
    private final Path file;
    private final String[] header;

    public CsvWriter(Path file, String... header) throws IOException {
        this.file = file;
        this.header = header;

        Files.createDirectories(file.getParent());

        if (!Files.exists(file)) {
            writeLine(List.of(header));
        }
    }

    public synchronized void writeLine(List<String> values) throws IOException {
        String line = toCsv(values) + System.lineSeparator();
        Files.writeString(
                file,
                line,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }

    private String toCsv(List<String> values) {
        return values.stream()
                .map(CsvWriter::escape)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    private static String escape(String value) {
        if (value == null) return "";
        String v = value.replace("\"", "\"\"");
        return "\"" + v + "\"";
    }
}
