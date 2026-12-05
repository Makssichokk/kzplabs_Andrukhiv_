import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Показники звіту лабораторних №1–3, обчислені потоками (раніше — цикли). */
public final class CatalogMetrics {

    private CatalogMetrics() {
    }

    /**
     * @param books каталог
     * @return середня кількість сторінок; 0.0 для порожнього каталогу
     */
    public static double averagePages(List<Book> books) {
        return books.stream().collect(Collectors.summarizingInt(Book::getPages)).getAverage();
    }

    /**
     * @param books каталог
     * @return найдорожча книжка (перша за порядком, якщо ціни рівні) або порожній {@link Optional}
     */
    public static Optional<Book> mostExpensive(List<Book> books) {
        return books.stream().max(Comparator.comparingDouble(Book::getPrice));
    }

    /**
     * @param books каталог
     * @return сумарна ціна всіх книжок
     */
    public static double totalPrice(List<Book> books) {
        return books.stream().mapToDouble(Book::getPrice).sum();
    }
}
