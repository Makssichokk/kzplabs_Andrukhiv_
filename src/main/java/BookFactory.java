/** Єдине місце, де за форматом обирається конкретний підтип книжки. */
public final class BookFactory {

    private BookFactory() {
    }

    /**
     * Створює книжку потрібного підтипу.
     *
     * @param format формат
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @return {@link PrintedBook} або {@link ElectronicBook}
     */
    public static Book create(BookFormat format, String title, String author, int pages, double price) {
        return switch (format) {
            case PRINTED -> new PrintedBook(title, author, pages, price);
            case ELECTRONIC -> new ElectronicBook(title, author, pages, price);
        };
    }

    /**
     * Розбирає CSV-рядок {@code title;author;pages;price[;format]}. Чотири поля дають друковану
     * книжку (сумісність з лабораторною №2). П'яте поле допускається лише зі значенням
     * {@code printed} або {@code electronic}; будь-яке інше п'яте поле вважається зайвим,
     * тож повідомлення про помилку лишається таким самим, як у лабораторній №2.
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
        } else if (parts.length != 4) {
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
        return create(format, parts[0], parts[1], pages, price);
    }
}
