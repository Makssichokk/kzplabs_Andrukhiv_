import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Універсальний рефлексивний експортер у CSV. Не знає доменних класів: колонки визначає лише
 * анотація {@link CsvColumn}. Клас передається окремо, щоб заголовок можна було побудувати
 * й для порожнього списку (через стирання типів з {@code List<T>} його отримати неможливо).
 *
 * @param <T> тип записів
 */
public final class CsvExporter<T> {

    private final Class<T> type;
    private final List<Field> fields = new ArrayList<>();
    private final List<String> headers = new ArrayList<>();

    /**
     * Аналізує клас: відбирає нестатичні поля з {@link CsvColumn}, перевіряє унікальність назв
     * і доступність полів, сортує їх за Java-іменем (порядок {@code getDeclaredFields()} не гарантований).
     *
     * @param type клас записів
     * @throws CsvExportException якщо немає анотованих полів, назви повторюються або немає доступу
     */
    public CsvExporter(Class<T> type) throws CsvExportException {
        this.type = type;
        List<Field> annotated = new ArrayList<>();
        for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && field.isAnnotationPresent(CsvColumn.class)) {
                annotated.add(field);
            }
        }
        if (annotated.isEmpty()) {
            throw new CsvExportException("У класі " + type.getSimpleName() + " немає полів з анотацією @CsvColumn.");
        }
        annotated.sort(Comparator.comparing(Field::getName));
        Set<String> seen = new HashSet<>();
        for (Field field : annotated) {
            String name = field.getAnnotation(CsvColumn.class).value();
            if (!seen.add(name)) {
                throw new CsvExportException("Назва стовпця повторюється: " + name);
            }
            if (!field.trySetAccessible()) {
                throw new CsvExportException("Немає доступу до поля " + field.getName());
            }
            fields.add(field);
            headers.add(name);
        }
    }

    /** @return назви стовпців у порядку експорту */
    public List<String> headers() {
        return List.copyOf(headers);
    }

    /** @return рядок заголовка CSV без перенесення рядка */
    public String header() {
        return String.join(",", headers);
    }

    /**
     * Екранує значення: кома, лапка або перенесення рядка → значення в лапках, лапки подвоюються.
     *
     * @param value значення
     * @return значення для CSV
     */
    public static String escape(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    /**
     * Формує текст CSV: заголовок і по одному рядку на запис. Рядки закінчуються символом {@code \n}.
     *
     * @param items записи
     * @return текст документа
     * @throws CsvExportException якщо поле неможливо прочитати
     */
    public String toCsv(List<? extends T> items) throws CsvExportException {
        StringBuilder sb = new StringBuilder(header()).append('\n');
        for (T item : items) {
            List<String> values = new ArrayList<>();
            for (Field field : fields) {
                try {
                    Object value = field.get(item);
                    values.add(value == null ? "" : escape(String.valueOf(value)));
                } catch (IllegalAccessException e) {
                    throw new CsvExportException("Не вдалося прочитати поле " + field.getName(), e);
                }
            }
            sb.append(String.join(",", values)).append('\n');
        }
        return sb.toString();
    }

    /**
     * Записує CSV у файл у кодуванні UTF-8.
     *
     * @param path  файл
     * @param items записи
     * @throws CsvExportException якщо файл неможливо записати або поле неможливо прочитати
     */
    public void write(Path path, List<? extends T> items) throws CsvExportException {
        String text = toCsv(items);
        try {
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CsvExportException("Не вдалося записати файл " + path, e);
        }
    }

    /** @return клас записів, для якого створено експортер */
    public Class<T> type() {
        return type;
    }
}
