import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке потрапляє в CSV-стовпець. Анотація лише зберігає метадані (назву стовпця);
 * експорт виконує {@link CsvExporter}, який читає її рефлексією під час виконання.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /** @return назва стовпця в заголовку CSV */
    String value();
}
