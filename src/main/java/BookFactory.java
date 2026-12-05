/** Єдине місце, де за форматом обирається конкретний підтип книжки. */
public final class BookFactory {

    private BookFactory() {
    }

    /**
     * Створює книжку без року й жанру.
     *
     * @param format формат
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @return {@link PrintedBook} або {@link ElectronicBook}
     */
    public static Book create(BookFormat format, String title, String author, int pages, double price) {
        return create(format, title, author, pages, price, null, null);
    }

    /**
     * Створює книжку потрібного підтипу з необов'язковими роком і жанром.
     *
     * @param format формат
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @param year   рік видання або {@code null}
     * @param genre  жанр або {@code null}
     * @return {@link PrintedBook} або {@link ElectronicBook}
     */
    public static Book create(BookFormat format, String title, String author, int pages, double price,
                              Integer year, String genre) {
        return switch (format) {
            case PRINTED -> new PrintedBook(title, author, pages, price, year, genre);
            case ELECTRONIC -> new ElectronicBook(title, author, pages, price, year, genre);
        };
    }

    /**
     * Розбирає CSV-рядок. Допустимі форми (кількість полів визначає зміст):
     * <ul>
     *   <li>4 поля {@code title;author;pages;price} — друкована книжка (лабораторні №2–3);</li>
     *   <li>5 полів, п'яте {@code printed} або {@code electronic} — формат (лабораторна №3);
     *       будь-яке інше п'яте поле вважається зайвим, повідомлення лишається як у лабораторній №2;</li>
     *   <li>6 полів {@code ...;year;genre} — рік і жанр, формат друкований;</li>
     *   <li>7 полів {@code ...;year;genre;format}.</li>
     * </ul>
     *
     * @param line CSV-рядок
     * @return книжка потрібного підтипу
     * @throws IllegalArgumentException якщо рядок порожній, має хибну кількість полів,
     *                                  нечислові дані або значення порушують правила
     */
    public static Book fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("Порожній рядок.");
        }
        String[] parts = line.split(";", -1);
        BookFormat format = BookFormat.PRINTED;
        if (parts.length == 5) {
            BookFormat parsed = BookFormat.fromCode(parts[4]);
            if (parsed == null) {
                throw new IllegalArgumentException("Неправильна кількість полів.");
            }
            format = parsed;
        } else if (parts.length == 7) {
            BookFormat parsed = BookFormat.fromCode(parts[6]);
            if (parsed == null) {
                throw new IllegalArgumentException("Невідомий формат книжки.");
            }
            format = parsed;
        } else if (parts.length != 4 && parts.length != 6) {
            throw new IllegalArgumentException("Неправильна кількість полів.");
        }
        int pages;
        double price;
        Integer year = null;
        String genre = null;
        try {
            pages = Integer.parseInt(parts[2].trim());
            price = Double.parseDouble(parts[3].trim().replace(',', '.'));
            if (parts.length >= 6) {
                year = Integer.parseInt(parts[4].trim());
                genre = parts[5];
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неправильний формат числових даних.", e);
        }
        return create(format, parts[0], parts[1], pages, price, year, genre);
    }
}
