import java.util.Objects;

/**
 * Експортне представлення книжки варіанта 1: назва, автор, рік, сторінки, жанр.
 * Поля позначено {@link CsvColumn}; ціни тут немає (її зберігає {@link Book}).
 */
public final class BookRecord {

    @CsvColumn("назва")
    private final String title;
    @CsvColumn("автор")
    private final String author;
    @CsvColumn("рік")
    private final int year;
    @CsvColumn("сторінки")
    private final int pages;
    @CsvColumn("жанр")
    private final String genre;

    /**
     * Створює запис і перевіряє інваріанти.
     *
     * @param title  назва, не порожня
     * @param author автор, не порожній
     * @param year   рік від 1450 до 2100
     * @param pages  кількість сторінок, більше 0
     * @param genre  жанр, не порожній
     * @throws IllegalArgumentException якщо значення порушує правила
     */
    public BookRecord(String title, String author, int year, int pages, String genre) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Назва книжки відсутня.");
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Автор книжки відсутній.");
        }
        if (year < 1450 || year > 2100) {
            throw new IllegalArgumentException("Рік має бути від 1450 до 2100.");
        }
        if (pages <= 0) {
            throw new IllegalArgumentException("Кількість сторінок має бути більшою за 0.");
        }
        if (genre == null || genre.isBlank()) {
            throw new IllegalArgumentException("Жанр відсутній.");
        }
        this.title = title;
        this.author = author;
        this.year = year;
        this.pages = pages;
        this.genre = genre;
    }

    /**
     * Перетворює книжку каталогу на запис для експорту.
     *
     * @param book книжка з відомими роком і жанром
     * @return запис
     * @throws IllegalArgumentException якщо рік чи жанр невідомі або рік поза межами 1450–2100
     */
    public static BookRecord from(Book book) {
        if (book.getYear().isEmpty()) {
            throw new IllegalArgumentException("Рік невідомий.");
        }
        if (Book.UNKNOWN_GENRE.equals(book.getGenre())) {
            throw new IllegalArgumentException("Жанр невідомий.");
        }
        return new BookRecord(book.getTitle(), book.getAuthor(), book.getYear().getAsInt(),
                book.getPages(), book.getGenre());
    }

    /**
     * Створює запис зі значень CSV у порядку заголовка експортера: автор, жанр, сторінки, назва, рік.
     *
     * @param author автор
     * @param genre  жанр
     * @param pages  сторінки (текст)
     * @param title  назва
     * @param year   рік (текст)
     * @return запис
     * @throws NumberFormatException    якщо сторінки або рік не є цілими числами
     * @throws IllegalArgumentException якщо значення порушує правила
     */
    public static BookRecord fromCsv(String author, String genre, String pages, String title, String year) {
        return new BookRecord(title, author, Integer.parseInt(year.trim()), Integer.parseInt(pages.trim()), genre);
    }

    /** @return назва */
    public String getTitle() {
        return title;
    }

    /** @return автор */
    public String getAuthor() {
        return author;
    }

    /** @return рік */
    public int getYear() {
        return year;
    }

    /** @return кількість сторінок */
    public int getPages() {
        return pages;
    }

    /** @return жанр */
    public String getGenre() {
        return genre;
    }

    /** Рівність за всіма п'ятьма полями: перевіряє повну цілісність даних після імпорту. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BookRecord other = (BookRecord) o;
        return year == other.year && pages == other.pages && title.equals(other.title)
                && author.equals(other.author) && genre.equals(other.genre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, author, year, pages, genre);
    }

    @Override
    public String toString() {
        return title + " (" + author + ", " + year + ", " + pages + " стор., " + genre + ")";
    }
}
