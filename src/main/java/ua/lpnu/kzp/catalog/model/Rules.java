package ua.lpnu.kzp.catalog.model;

/** Спільні правила перевірки полів книги (використовують Book і BookRecord). */
public final class Rules {
    public static final int MIN_YEAR = 1450;
    public static final int MAX_YEAR = 2100;

    private Rules() {
    }

    public static String title(String value) {
        return text(value, "назва не може бути порожньою");
    }

    public static String author(String value) {
        return text(value, "автор не може бути порожнім");
    }

    public static String genre(String value) {
        return text(value, "жанр не може бути порожнім");
    }

    public static int year(int value) {
        if (value < MIN_YEAR || value > MAX_YEAR) {
            throw new IllegalArgumentException(
                    "рік має бути від " + MIN_YEAR + " до " + MAX_YEAR);
        }
        return value;
    }

    public static int pages(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("кількість сторінок має бути більшою за 0");
        }
        return value;
    }

    public static double price(double value) {
        if (Double.isNaN(value) || value < 0) {
            throw new IllegalArgumentException("ціна не може бути від'ємною");
        }
        return value;
    }

    private static String text(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.strip();
    }
}
