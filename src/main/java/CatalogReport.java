import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Locale;

/** Завантаження записів каталогу та формування звіту (формат як у лабораторній №1). */
public final class CatalogReport {

    /**
     * Результат обробки CSV: коректні книжки та повідомлення про помилки.
     *
     * @param books  коректні книжки
     * @param errors повідомлення виду «Рядок N: причина»
     */
    public record LoadResult(List<Book> books, List<String> errors) {
        /** Робить незмінні копії списків. */
        public LoadResult {
            books = List.copyOf(books);
            errors = List.copyOf(errors);
        }
    }

    private static final int RECENT_FROM_YEAR = 2020;
    private static final int TOP_N = 5;

    private CatalogReport() {
    }

    /**
     * Перетворює рядки CSV на книжки. Некоректний рядок не потрапляє до списку книжок,
     * а його номер (з 1) і причина записуються в список помилок.
     *
     * @param lines рядки вхідного файлу
     * @return коректні книжки й помилки
     */
    public static LoadResult load(List<String> lines) {
        List<Book> books = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            try {
                books.add(BookFactory.fromCsv(lines.get(i)));
            } catch (IllegalArgumentException e) {
                errors.add("Рядок " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new LoadResult(books, errors);
    }

    /**
     * Формує текст звіту: кількість, середня кількість сторінок, найдорожча книжка,
     * сумарна вартість і розділ «Перевірка даних».
     *
     * @param result результат {@link #load(List)}
     * @return текст звіту
     */
    public static String build(LoadResult result) {
        List<Book> books = result.books();
        StringBuilder sb = new StringBuilder();
        sb.append("Звіт про каталог книжок\n");
        sb.append("Кількість коректних книжок: ").append(books.size()).append('\n');
        if (books.isEmpty()) {
            sb.append("Дані для статистики відсутні.\n");
        } else {
            double avgPages = CatalogMetrics.averagePages(books);
            Book top = CatalogMetrics.mostExpensive(books).orElseThrow();
            double total = CatalogMetrics.totalPrice(books);
            sb.append(String.format(Locale.ROOT, "Середня кількість сторінок: %.2f%n", avgPages));
            sb.append(String.format(Locale.ROOT, "Найдорожча книжка: %s (%s), %.2f грн%n",
                    top.getTitle(), top.getAuthor(), top.getPrice()));
            sb.append(String.format(Locale.ROOT, "Сумарна вартість каталогу: %.2f грн%n", total));
        }
        sb.append("\nПеревірка даних\n");
        if (result.errors().isEmpty()) {
            sb.append("Помилок не виявлено.\n");
        } else {
            result.errors().forEach(e -> sb.append(e).append('\n'));
        }
        return sb.toString();
    }

    /**
     * Формує розділ «Вартість читання». Цикл викликає {@code readingCost()} через спільний тип
     * {@link Book}: реалізацію обирає фактичний підтип, перевірок типу тут немає.
     *
     * @param books книжки різних підтипів
     * @return текст розділу
     */
    public static String buildReadingCosts(List<? extends Book> books) {
        StringBuilder sb = new StringBuilder("\nВартість читання:\n");
        double total = 0;
        for (Book book : books) {
            double cost = book.readingCost();
            total += cost;
            sb.append(String.format(Locale.ROOT, "%s (%s, %s): %.2f грн%n",
                    book.getTitle(), book.getAuthor(), book.getFormat().label(), cost));
        }
        sb.append(String.format(Locale.ROOT, "Сумарна вартість читання: %.2f грн%n", total));
        return sb.toString();
    }

    /**
     * Формує розділ «Запити»: п'ять запитів Stream API й, за потреби, пошук через {@link java.util.Optional}.
     *
     * @param books     коректні книжки
     * @param findTitle назва для пошуку або {@code null}, якщо пошук не потрібен
     * @return текст розділу
     */
    public static String buildQueries(List<Book> books, String findTitle) {
        StringBuilder sb = new StringBuilder("\nЗапити:\n");
        List<Book> recent = BookQueries.recent(books, RECENT_FROM_YEAR);
        sb.append("Видані з ").append(RECENT_FROM_YEAR).append(" року: ")
                .append(recent.isEmpty() ? "немає"
                        : recent.stream().map(Book::getTitle).collect(Collectors.joining(", ")))
                .append('\n');
        List<String> titles = BookQueries.titles(books);
        sb.append("Назви всіх книжок: ")
                .append(titles.isEmpty() ? "немає" : String.join(", ", titles)).append('\n');
        Map<String, Long> genres = BookQueries.countByGenre(books);
        sb.append("Кількість за жанрами: ")
                .append(genres.isEmpty() ? "немає даних"
                        : genres.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                                .collect(Collectors.joining(", ")))
                .append('\n');
        IntSummaryStatistics stats = BookQueries.pageStatistics(books);
        if (stats.getCount() == 0) {
            sb.append("Статистика сторінок: немає даних\n");
        } else {
            sb.append(String.format(Locale.ROOT,
                    "Статистика сторінок: кількість=%d, мінімум=%d, середнє=%.2f, максимум=%d%n",
                    stats.getCount(), stats.getMin(), stats.getAverage(), stats.getMax()));
        }
        List<Book> top = BookQueries.top(books, TOP_N);
        if (top.isEmpty()) {
            sb.append("Перші ").append(TOP_N).append(" за кількістю сторінок: немає даних\n");
        } else {
            sb.append("Перші ").append(TOP_N).append(" за кількістю сторінок:\n");
            for (int i = 0; i < top.size(); i++) {
                sb.append(String.format(Locale.ROOT, "%d. %s (%d стор.)%n",
                        i + 1, top.get(i).getTitle(), top.get(i).getPages()));
            }
        }
        if (findTitle != null) {
            sb.append("Пошук \"").append(findTitle).append("\": ")
                    .append(BookQueries.findByTitle(books, findTitle).map(Book::toString).orElse("не знайдено"))
                    .append('\n');
        }
        return sb.toString();
    }
}
