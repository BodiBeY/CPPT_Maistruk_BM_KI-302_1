package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Типобезпечне сховище об'єктів у пам'яті (лабораторна робота № 5).
 *
 * <p>Параметр типу {@code T} задається під час створення: {@code Repository<Parcel>}
 * приймає лише посилки, і приведення типів не потрібні. Зовнішній код отримує
 * незмінні знімки й не може змінити внутрішній список.
 *
 * @param <T> тип записів
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /**
     * Створює порожнє сховище.
     */
    public Repository() {
        // Початковий стан — порожній список.
    }

    /**
     * Додає запис у кінець сховища.
     *
     * @param item запис, не {@code null}
     * @throws NullPointerException якщо {@code item} дорівнює {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис не може бути null"));
    }

    /**
     * Повертає незмінний знімок усіх записів у порядку додавання.
     *
     * @return копія списку; зміни сховища після виклику її не зачіпають
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає записи, що задовольняють умову.
     *
     * <p>{@code Predicate<? super T>} дозволяє передати умову над супертипом,
     * наприклад {@code Predicate<Object>} для {@code Repository<Parcel>}.
     *
     * @param condition умова відбору, не {@code null}
     * @return незмінний список у порядку додавання
     * @throws NullPointerException якщо {@code condition} дорівнює {@code null}
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "Умова не може бути null");
        return items.stream()
                .filter(condition)
                .toList();
    }

    /**
     * Повертає кількість записів.
     *
     * @return кількість доданих записів
     */
    public int size() {
        return items.size();
    }
}
