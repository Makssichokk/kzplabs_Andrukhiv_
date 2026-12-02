import java.util.ArrayList;
import java.util.Comparator;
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
            double avgPages = books.stream().mapToInt(Book::getPages).average().orElse(0);
            Book top = books.stream().max(Comparator.comparingDouble(Book::getPrice)).orElseThrow();
            double total = books.stream().mapToDouble(Book::getPrice).sum();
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
}
