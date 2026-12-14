package dev.chetan.categoriser.transaction;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses a CSV with header {@code date,description,amount} (ISO dates, e.g. 2026-11-03).
 * Supports double-quoted fields containing commas.
 */
public final class CsvParser {

    public static final int MAX_ROWS = 500;

    private CsvParser() {
    }

    public static List<Transaction> parse(InputStream in) throws IOException {
        List<Transaction> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.toLowerCase().replace(" ", "").startsWith("date,description,amount")) {
                throw new IllegalArgumentException("CSV header must be: date,description,amount");
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                List<String> cols = splitLine(line);
                if (cols.size() < 3) {
                    throw new IllegalArgumentException("Line " + lineNo + ": expected 3 columns");
                }
                try {
                    rows.add(new Transaction(
                            LocalDate.parse(cols.get(0).trim()),
                            cols.get(1).trim(),
                            new BigDecimal(cols.get(2).trim())));
                } catch (DateTimeParseException | NumberFormatException e) {
                    throw new IllegalArgumentException("Line " + lineNo + ": " + e.getMessage());
                }
                if (rows.size() > MAX_ROWS) {
                    throw new IllegalArgumentException("Too many rows (max " + MAX_ROWS + ")");
                }
            }
        }
        return rows;
    }

    static List<String> splitLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                out.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        out.add(current.toString());
        return out;
    }
}
