import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Абстрактна книжка каталогу: спільні незмінні поля та інваріанти.
 * Конкретну поведінку (формат і вартість читання) задають підтипи.
 */
public abstract class Book {

    private final String title;
    private final String author;
    private final PagePrice pagePrice;
    private final Integer year;
    private final String genre;

    /** Підпис жанру для записів, у яких жанр невідомий. */
    public static final String UNKNOWN_GENRE = "Не вказано";

    /**
     * Перевіряє спільні інваріанти. Викликається з конструкторів підтипів через {@code super(...)}.
     *
     * @param title  назва, не null і не порожня
     * @param author автор, не null і не порожній
     * @param pages  кількість сторінок, більше 0
     * @param price  ціна, скінченна і не менша за 0
     * @throws IllegalArgumentException якщо значення порушує правила
     */
    protected Book(String title, String author, int pages, double price) {
        this(title, author, pages, price, null, null);
    }

    /**
     * Те саме, що й попередній конструктор, з необов'язковими роком видання та жанром.
     *
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @param year   рік видання від 1000 до 2100 або {@code null}, якщо невідомий
     * @param genre  жанр (не порожній) або {@code null}, якщо невідомий
     * @throws IllegalArgumentException якщо значення порушує правила
     */
    protected Book(String title, String author, int pages, double price, Integer year, String genre) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Назва книжки відсутня.");
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Автор книжки відсутній.");
        }
        this.title = title.trim();
        this.author = author.trim();
        this.pagePrice = new PagePrice(pages, price);
        if (year != null && (year < 1000 || year > 2100)) {
            throw new IllegalArgumentException("Рік видання має бути від 1000 до 2100.");
        }
        if (genre != null && genre.isBlank()) {
            throw new IllegalArgumentException("Жанр відсутній.");
        }
        this.year = year;
        this.genre = genre == null ? null : genre.trim();
    }

    /** @return рік видання; порожній {@link OptionalInt}, якщо рік невідомий */
    public final OptionalInt getYear() {
        return year == null ? OptionalInt.empty() : OptionalInt.of(year);
    }

    /** @return жанр або {@link #UNKNOWN_GENRE}, якщо жанр невідомий */
    public final String getGenre() {
        return genre == null ? UNKNOWN_GENRE : genre;
    }

    /** @return формат книжки */
    public abstract BookFormat getFormat();

    /** @return вартість читання: у кожного підтипу своє правило */
    public abstract double readingCost();

    /** @return назва книжки */
    public final String getTitle() {
        return title;
    }

    /** @return автор книжки */
    public final String getAuthor() {
        return author;
    }

    /** @return пара «сторінки + ціна» */
    public final PagePrice getPagePrice() {
        return pagePrice;
    }

    /** @return кількість сторінок */
    public final int getPages() {
        return pagePrice.pages();
    }

    /** @return ціна в гривнях */
    public final double getPrice() {
        return pagePrice.price();
    }

    /**
     * Книжки рівні, якщо мають однаковий конкретний клас, назву й автора.
     * Ціна та сторінки у рівність не входять.
     */
    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Book other = (Book) o;
        return title.equals(other.title) && author.equals(other.author);
    }

    /** Обчислюється з тих самих складових, що й {@link #equals(Object)}: клас, назва, автор. */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass().getName(), title, author);
    }

    @Override
    public String toString() {
        String base = String.format(Locale.ROOT, "%s | %s | %d стор. | %.2f грн | %s",
                title, author, getPages(), getPrice(), getFormat().label());
        String yearPart = year == null ? "" : " | " + year;
        String genrePart = genre == null ? "" : " | " + genre;
        return base + yearPart + genrePart;
    }
}
