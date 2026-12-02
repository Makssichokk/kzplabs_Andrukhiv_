import java.util.Locale;
import java.util.Objects;

/**
 * Абстрактна книжка каталогу: спільні незмінні поля та інваріанти.
 * Конкретну поведінку (формат і вартість читання) задають підтипи.
 */
public abstract class Book {

    private final String title;
    private final String author;
    private final PagePrice pagePrice;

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
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Назва книжки відсутня.");
        }
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Автор книжки відсутній.");
        }
        this.title = title.trim();
        this.author = author.trim();
        this.pagePrice = new PagePrice(pages, price);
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
        return String.format(Locale.ROOT, "%s | %s | %d стор. | %.2f грн | %s",
                title, author, getPages(), getPrice(), getFormat().label());
    }
}
