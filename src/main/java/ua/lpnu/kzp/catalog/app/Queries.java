package ua.lpnu.kzp.catalog.app;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import ua.lpnu.kzp.catalog.model.Book;

/** Звіти й запити над каталогом (Stream API). Повертають рядки, нічого не друкують. */
public final class Queries {
    private Queries() {
    }

    static String money(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String line(Book b) {
        return b.title() + " — " + b.author() + " (" + b.year() + "), " + b.pages()
                + " стор., " + b.kind() + ", " + money(b.finalPrice()) + " грн";
    }

    public static List<String> report(List<Book> books) {
        List<String> lines = new java.util.ArrayList<>();
        lines.add("Каталог книжок (" + books.size() + ")");
        books.stream()
                .sorted(Comparator.comparing(Book::title).thenComparing(Book::author))
                .forEach(b -> lines.add("  " + line(b)));
        return lines;
    }

    public static List<String> analytics(List<Book> books) {
        List<String> lines = new java.util.ArrayList<>();
        lines.add("Книг у каталозі: " + books.size());
        double avg = books.stream().mapToInt(Book::pages).average().orElse(0.0);
        lines.add("Середня кількість сторінок: " + money(avg));
        lines.add("Найдовша книга: " + books.stream()
                .max(Comparator.comparingInt(Book::pages).thenComparing(Book::title))
                .map(Book::toString).orElse("немає"));
        lines.add("Книги за жанрами:");
        Map<String, Long> byGenre = books.stream().collect(
                Collectors.groupingBy(Book::genre, TreeMap::new, Collectors.counting()));
        byGenre.forEach((g, n) -> lines.add("  " + g + ": " + n));
        lines.add("Книги за видом:");
        Map<String, Long> byKind = books.stream().collect(
                Collectors.groupingBy(Book::kind, TreeMap::new, Collectors.counting()));
        byKind.forEach((k, n) -> lines.add("  " + k + ": " + n));
        lines.add("Автори: " + books.stream().map(Book::author).distinct().sorted()
                .collect(Collectors.joining(", ")));
        lines.add("Вартість з урахуванням знижок: "
                + money(books.stream().mapToDouble(Book::finalPrice).sum()) + " грн");
        return lines;
    }

    /** Пошук за фрагментом назви або автора без урахування регістру. */
    public static boolean matches(Book book, String text) {
        String needle = text.toLowerCase(Locale.ROOT);
        return book.title().toLowerCase(Locale.ROOT).contains(needle)
                || book.author().toLowerCase(Locale.ROOT).contains(needle);
    }
}
