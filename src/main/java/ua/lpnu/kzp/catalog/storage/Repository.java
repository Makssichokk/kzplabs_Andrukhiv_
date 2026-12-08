package ua.lpnu.kzp.catalog.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Параметризоване сховище елементів типу T (raw types не застосовуються). */
public final class Repository<T> {
    private final List<T> items = new ArrayList<>();

    /** Додає елемент; null відхиляється через NullPointerException. */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "елемент не може бути null"));
    }

    /** Незмінний знімок: пізніші add на нього не впливають. */
    public List<T> all() {
        return List.copyOf(items);
    }

    /** Незмінний список елементів, що задовольняють умову, у порядку додавання. */
    public List<T> find(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate, "умова не може бути null");
        return items.stream().filter(predicate).toList();
    }

    public int size() {
        return items.size();
    }
}
