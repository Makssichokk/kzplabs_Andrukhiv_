import java.util.Locale;

/**
 * Незмінна сутність «книжка» з каталогу.
 *
 * <p>Стан інкапсульований: усі поля {@code private final}, setter-ів немає.
 * Валідація виконується в конструкторі, тому існуючий об'єкт завжди коректний.
 */
public final class Book {

    private final String title;
    private final String author;
    private final PagePrice pagePrice;

    /**
     * Створює книжку та перевіряє всі інваріанти.
     *
     * @param title  назва, не null і не порожня
     * @param author автор, не null і не порожній
     * @param pages  кількість сторінок, більше 0
     * @param price  ціна, скінченна і не менша за 0
     * @throws IllegalArgumentException якщо будь-яке значення порушує правила
     */
    public Book(String title, String author, int pages, double price) {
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

    /**
     * Створює книжку з одного CSV-рядка формату {@code title;author;pages;price}.
     * Кома в ціні замінюється крапкою. Правила предметної валідації не
     * дублюються: їх перевіряють конструктор {@link Book} і {@link PagePrice}.
     *
     * @param line CSV-рядок
     * @return коректна книжка
     * @throws IllegalArgumentException якщо рядок порожній, має не 4 поля,
     *                                  містить нечислові дані або хибні значення
     */
    public static Book fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("Порожній рядок.");
        }
        String[] parts = line.split(";", -1);
        if (parts.length != 4) {
            throw new IllegalArgumentException("Неправильна кількість полів.");
        }
        int pages;
        double price;
        try {
            pages = Integer.parseInt(parts[2].trim());
            price = Double.parseDouble(parts[3].trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неправильний формат числових даних.", e);
        }
        return new Book(parts[0], parts[1], pages, price);
    }

    /** @return назва книжки */
    public String getTitle() {
        return title;
    }

    /** @return автор книжки */
    public String getAuthor() {
        return author;
    }

    /** @return пара «сторінки + ціна» (record, незмінний) */
    public PagePrice getPagePrice() {
        return pagePrice;
    }

    /** @return кількість сторінок */
    public int getPages() {
        return pagePrice.pages();
    }

    /** @return ціна в гривнях */
    public double getPrice() {
        return pagePrice.price();
    }

    /**
     * Текстове представлення; дробові числа форматуються через {@link Locale#ROOT},
     * тому результат не залежить від локалі ОС. Не замінює формат CSV.
     *
     * @return рядок виду {@code Назва | Автор | 100 стор. | 12.50 грн}
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s | %s | %d стор. | %.2f грн",
                title, author, getPages(), getPrice());
    }
}
