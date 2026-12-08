package ua.lpnu.kzp.catalog.bookio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import ua.lpnu.kzp.catalog.csv.CsvExportException;
import ua.lpnu.kzp.catalog.csv.CsvExporter;
import ua.lpnu.kzp.catalog.csv.CsvParser;

/** Імпорт CSV, створеного експортером, у список BookRecord. */
public final class BookCsvImporter {
    private static final int FIELD_COUNT = 5;

    private BookCsvImporter() {
    }

    public static List<BookRecord> read(Path path) throws CsvExportException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvExportException("Не вдалося прочитати файл " + path, e);
        }
        List<List<String>> records = CsvParser.parse(text, ',');
        if (records.isEmpty()) {
            throw new CsvExportException("Порожній CSV: немає заголовка");
        }
        String expected = new CsvExporter<>(BookRecord.class).header();
        String actual = String.join(",", records.get(0));
        if (!expected.equals(actual)) {
            throw new CsvExportException(
                    "Заголовок має бути: " + expected + "; знайдено: " + actual);
        }
        List<BookRecord> result = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            List<String> values = records.get(i);
            if (values.size() != FIELD_COUNT) {
                throw new CsvExportException("Запис " + i + ": очікується " + FIELD_COUNT
                        + " полів, знайдено " + values.size());
            }
            try {
                result.add(BookRecord.fromCsv(values));
            } catch (NumberFormatException e) {
                throw new CsvExportException("Запис " + i + ": хибний числовий формат", e);
            } catch (IllegalArgumentException e) {
                throw new CsvExportException("Запис " + i + ": " + e.getMessage(), e);
            }
        }
        return result;
    }
}
