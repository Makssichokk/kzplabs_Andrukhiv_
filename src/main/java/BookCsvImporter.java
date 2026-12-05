import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Предметний імпорт {@link BookRecord} із CSV, створеного {@link CsvExporter}. */
public final class BookCsvImporter {

    private BookCsvImporter() {
    }

    /**
     * Читає файл повністю, перевіряє заголовок і значення, створює записи з валідацією.
     *
     * @param path файл у кодуванні UTF-8
     * @return записи в порядку файла
     * @throws CsvExportException для будь-якої помилки файла, формату, числа чи валідації;
     *                            у повідомленні вказано номер запису, причина збережена в cause
     */
    public static List<BookRecord> read(Path path) throws CsvExportException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvExportException("Не вдалося прочитати файл " + path, e);
        }
        List<List<String>> rows = CsvParser.parse(text);
        if (rows.isEmpty()) {
            throw new CsvExportException("Порожній CSV: немає заголовка.");
        }
        CsvExporter<BookRecord> exporter = new CsvExporter<>(BookRecord.class);
        List<String> expected = exporter.headers();
        if (!rows.get(0).equals(expected)) {
            throw new CsvExportException("Заголовок має бути: " + exporter.header()
                    + "; знайдено: " + String.join(",", rows.get(0)));
        }
        List<BookRecord> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.size() != expected.size()) {
                throw new CsvExportException("Запис " + i + ": очікується " + expected.size()
                        + " полів, знайдено " + row.size());
            }
            try {
                result.add(BookRecord.fromCsv(row.get(0), row.get(1), row.get(2), row.get(3), row.get(4)));
            } catch (NumberFormatException e) {
                throw new CsvExportException("Запис " + i + ": хибний числовий формат", e);
            } catch (IllegalArgumentException e) {
                throw new CsvExportException("Запис " + i + ": " + e.getMessage(), e);
            }
        }
        return result;
    }
}
