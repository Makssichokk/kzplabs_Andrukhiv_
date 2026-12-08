package ua.lpnu.kzp.catalog.bookio;

import java.util.List;
import ua.lpnu.kzp.catalog.csv.CsvColumn;
import ua.lpnu.kzp.catalog.model.Book;
import ua.lpnu.kzp.catalog.model.Rules;

/**
 * Експортне представлення книги з полями варіанта №5. Ціна й вид книги не входять
 * до CSV. equals() і hashCode() враховують усі п'ять полів.
 */
public record BookRecord(
        @CsvColumn("назва") String title,
        @CsvColumn("автор") String author,
        @CsvColumn("рік") int year,
        @CsvColumn("сторінки") int pages,
        @CsvColumn("жанр") String genre) {

    public BookRecord {
        title = Rules.title(title);
        author = Rules.author(author);
        year = Rules.year(year);
        pages = Rules.pages(pages);
        genre = Rules.genre(genre);
    }

    /** Перетворює книгу основного каталогу на запис для експорту. */
    public static BookRecord from(Book book) {
        return new BookRecord(
                book.title(), book.author(), book.year(), book.pages(), book.genre());
    }

    /**
     * Створює запис зі значень у порядку стовпців експортера (author, genre, pages,
     * title, year). Порядок гарантує перевірка заголовка в BookCsvImporter.
     */
    public static BookRecord fromCsv(List<String> values) {
        return new BookRecord(
                values.get(3),
                values.get(0),
                Integer.parseInt(values.get(4).trim()),
                Integer.parseInt(values.get(2).trim()),
                values.get(1));
    }

    @Override
    public String toString() {
        return title + " — " + author + " (" + year + "), " + pages + " стор., " + genre;
    }
}
