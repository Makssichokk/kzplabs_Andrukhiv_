import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Параметризоване сховище в пам'яті. Тип елементів задається під час створення:
 * {@code new Repository<BookRecord>()}.
 *
 * @param <T> тип елементів
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /**
     * Додає елемент.
     *
     * @param item елемент
     * @throws NullPointerException якщо {@code item} дорівнює {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Елемент не може бути null."));
    }

    /** @return незмінний знімок: пізніші {@link #add} на нього не впливають */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Відбирає елементи за умовою без зміни сховища.
     *
     * @param predicate умова для {@code T} або будь-якого його предка
     * @return незмінний список збігів у порядку додавання
     */
    public List<T> find(Predicate<? super T> predicate) {
        return items.stream().filter(predicate).toList();
    }

    /** @return кількість елементів */
    public int size() {
        return items.size();
    }
}
