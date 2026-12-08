package ua.lpnu.kzp.catalog.csv;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Універсальний експортер: читає поля, позначені {@link CsvColumn}, через рефлексію.
 * Назв доменних класів не містить.
 */
public final class CsvExporter<T> {
    private final Class<T> type;
    private final List<Field> fields;
    private final List<String> columns;

    public CsvExporter(Class<T> type) throws CsvExportException {
        this.type = type;
        List<Field> found = new ArrayList<>();
        for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())
                    && field.isAnnotationPresent(CsvColumn.class)) {
                found.add(field);
            }
        }
        if (found.isEmpty()) {
            throw new CsvExportException(
                    "У класі " + type.getSimpleName() + " немає полів з анотацією @CsvColumn");
        }
        // getDeclaredFields() не гарантує порядок, тому сортуємо за Java-іменем.
        found.sort(Comparator.comparing(Field::getName));
        List<String> names = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        for (Field field : found) {
            String name = field.getAnnotation(CsvColumn.class).value();
            if (!unique.add(name)) {
                throw new CsvExportException("Повторна назва стовпця: " + name);
            }
            if (!field.trySetAccessible()) {
                throw new CsvExportException("Немає доступу до поля " + field.getName());
            }
            names.add(name);
        }
        this.fields = List.copyOf(found);
        this.columns = List.copyOf(names);
    }

    /** Заголовок будується за Class&lt;T&gt;, тому існує й для порожнього списку. */
    public String header() {
        return String.join(",", columns.stream().map(CsvExporter::escape).toList());
    }

    public String toCsv(Collection<? extends T> items) throws CsvExportException {
        StringBuilder text = new StringBuilder(header()).append('\n');
        for (T item : items) {
            List<String> values = new ArrayList<>();
            for (Field field : fields) {
                try {
                    Object value = field.get(item);
                    values.add(escape(value == null ? "" : String.valueOf(value)));
                } catch (IllegalAccessException e) {
                    throw new CsvExportException(
                            "Не вдалося прочитати поле " + field.getName(), e);
                }
            }
            text.append(String.join(",", values)).append('\n');
        }
        return text.toString();
    }

    public void write(Path path, Collection<? extends T> items) throws CsvExportException {
        String text = toCsv(items);
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvExportException("Не вдалося записати файл " + path, e);
        }
    }

    public Class<T> type() {
        return type;
    }

    /** Значення з комою, лапкою або переносом рядка беруться в лапки; лапки подвоюються. */
    public static String escape(String value) {
        if (value.indexOf(',') < 0 && value.indexOf('"') < 0
                && value.indexOf('\n') < 0 && value.indexOf('\r') < 0) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
