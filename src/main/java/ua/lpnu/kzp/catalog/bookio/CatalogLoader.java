package ua.lpnu.kzp.catalog.bookio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import ua.lpnu.kzp.catalog.csv.CsvExportException;
import ua.lpnu.kzp.catalog.csv.CsvParser;
import ua.lpnu.kzp.catalog.model.Book;
import ua.lpnu.kzp.catalog.model.ElectronicBook;
import ua.lpnu.kzp.catalog.model.PrintedBook;

/** Завантажує основний каталог (UTF-8, роздільник «;») у список книг. */
public final class CatalogLoader {
    public static final String HEADER = "type;title;author;year;pages;genre;price";
    private static final int FIELD_COUNT = 7;

    private CatalogLoader() {
    }

    public static List<Book> load(Path path) throws CsvExportException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvExportException("Не вдалося прочитати каталог " + path, e);
        }
        List<List<String>> records = CsvParser.parse(text, ';');
        if (records.isEmpty()) {
            throw new CsvExportException("Порожній каталог: немає заголовка");
        }
        String actual = String.join(";", records.get(0));
        if (!HEADER.equals(actual)) {
            throw new CsvExportException(
                    "Заголовок каталогу має бути: " + HEADER + "; знайдено: " + actual);
        }
        List<Book> books = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            List<String> v = records.get(i);
            if (v.size() != FIELD_COUNT) {
                throw new CsvExportException("Рядок каталогу " + i + ": очікується "
                        + FIELD_COUNT + " полів, знайдено " + v.size());
            }
            try {
                books.add(create(v));
            } catch (NumberFormatException e) {
                throw new CsvExportException(
                        "Рядок каталогу " + i + ": хибний числовий формат", e);
            } catch (IllegalArgumentException e) {
                throw new CsvExportException(
                        "Рядок каталогу " + i + ": " + e.getMessage(), e);
            }
        }
        return books;
    }

    private static Book create(List<String> v) {
        int year = Integer.parseInt(v.get(3).trim());
        int pages = Integer.parseInt(v.get(4).trim());
        double price = Double.parseDouble(v.get(6).trim());
        return switch (v.get(0).trim()) {
            case "printed" -> new PrintedBook(v.get(1), v.get(2), year, pages, v.get(5), price);
            case "electronic" ->
                new ElectronicBook(v.get(1), v.get(2), year, pages, v.get(5), price);
            default -> throw new IllegalArgumentException("невідомий вид книги: " + v.get(0));
        };
    }
}
