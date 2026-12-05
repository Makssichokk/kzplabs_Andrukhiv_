import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Запити Stream API до каталогу. Кожен запит приймає колекцію книжок спільного типу {@link Book},
 * не змінює її, не містить ручних циклів і не форматує вивід.
 */
public final class BookQueries {

    private static final Comparator<Book> BY_PAGES_DESC_THEN_TITLE =
            Comparator.comparingInt(Book::getPages).reversed().thenComparing(Book::getTitle);

    private BookQueries() {
    }

    /**
     * Запит 1: книжки, видані не раніше вказаного року. Книжки з невідомим роком пропускаються.
     *
     * @param books    каталог
     * @param fromYear найменший рік
     * @return незмінний список
     */
    public static List<Book> recent(List<Book> books, int fromYear) {
        return books.stream()
                .filter(b -> b.getYear().isPresent() && b.getYear().getAsInt() >= fromYear)
                .toList();
    }

    /**
     * Запит 2: назви всіх книжок у порядку каталогу (дублікати зберігаються).
     *
     * @param books каталог
     * @return незмінний список назв
     */
    public static List<String> titles(List<Book> books) {
        return books.stream().map(Book::getTitle).toList();
    }

    /**
     * Запит 3: кількість книжок за жанрами. {@link TreeMap} дає стабільний порядок жанрів;
     * невідомий жанр потрапляє в групу {@link Book#UNKNOWN_GENRE}.
     *
     * @param books каталог
     * @return карта «жанр → кількість»
     */
    public static Map<String, Long> countByGenre(List<Book> books) {
        return books.stream()
                .collect(Collectors.groupingBy(Book::getGenre, TreeMap::new, Collectors.counting()));
    }

    /**
     * Запит 4: статистика кількості сторінок (кількість, сума, мінімум, середнє, максимум).
     *
     * @param books каталог
     * @return статистика; для порожнього каталогу {@code getCount()} дорівнює 0
     */
    public static IntSummaryStatistics pageStatistics(List<Book> books) {
        return books.stream().collect(Collectors.summarizingInt(Book::getPages));
    }

    /**
     * Запит 5: перші N книжок за кількістю сторінок (за спаданням), за рівності — за назвою.
     * Спершу {@code sorted}, потім {@code limit}.
     *
     * @param books каталог
     * @param n     скільки книжок узяти, не менше 0
     * @return незмінний список
     * @throws IllegalArgumentException якщо {@code n} від'ємне
     */
    public static List<Book> top(List<Book> books, int n) {
        if (n < 0) {
            throw new IllegalArgumentException("N не може бути від'ємним.");
        }
        return books.stream().sorted(BY_PAGES_DESC_THEN_TITLE).limit(n).toList();
    }

    /**
     * Запит 6: перша книжка з указаною назвою (крайові пробіли ігноруються).
     *
     * @param books каталог
     * @param title назва; {@code null} дає порожній результат
     * @return {@link Optional} з першим збігом або {@link Optional#empty()}
     */
    public static Optional<Book> findByTitle(List<Book> books, String title) {
        if (title == null) {
            return Optional.empty();
        }
        String key = title.trim();
        return books.stream().filter(b -> b.getTitle().equals(key)).findFirst();
    }
}
