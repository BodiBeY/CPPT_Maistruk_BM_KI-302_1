package ua.lpnu.kzp;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке {@link CsvExporter} записує як CSV-стовпець (лабораторна робота № 5).
 *
 * <p>{@link RetentionPolicy#RUNTIME} залишає анотацію в class-файлі й доступною для
 * рефлексії під час виконання; {@link ElementType#FIELD} дозволяє ставити її лише над полями.
 * Анотація задає тільки текст заголовка. Порядок стовпців визначає експортер:
 * сортування Java-імен полів.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /**
     * Повертає заголовок CSV-стовпця.
     *
     * @return текст заголовка, наприклад {@code "номер"}
     */
    String value();
}
