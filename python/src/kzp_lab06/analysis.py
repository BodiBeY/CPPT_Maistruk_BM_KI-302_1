"""Обчислення над записами: відбір, агрегування, унікальні значення.

Функції не відкривають файлів і не форматують текст: вони повертають дані.
"""

from collections.abc import Sequence
from typing import TypedDict

from .loader import Parcel

#: Статус, за яким відбираються посилки (варіант 15).
IN_TRANSIT = "in_transit"

#: Числові поля, які можна передати як метрики в :func:`summarize`.
NUMERIC_FIELDS: frozenset[str] = frozenset({"weight", "days"})


class Summary(TypedDict):
    """Усі показники звіту варіанта 15."""

    count: int
    average_weight: float | None
    longest: Parcel | None
    in_transit: list[Parcel]
    count_by_city: dict[str, int]
    cities: set[str]
    minimum_weight: float
    heavy: dict[str, object]


def in_transit(records: Sequence[Parcel]) -> list[Parcel]:
    """Повертає посилки зі статусом ``in_transit`` у порядку входу."""
    return [record for record in records if record["status"] == IN_TRANSIT]


def cities(records: Sequence[Parcel]) -> set[str]:
    """Повертає множину міст (кожне місто один раз)."""
    return {record["city"] for record in records}


def count_by_city(records: Sequence[Parcel]) -> dict[str, int]:
    """Рахує посилки за містом; ключі впорядковано за алфавітом (за кодами символів)."""
    return {
        city: sum(1 for record in records if record["city"] == city)
        for city in sorted(cities(records))
    }


def average_weight(records: Sequence[Parcel]) -> float | None:
    """Повертає середню вагу або ``None`` для порожнього набору."""
    if not records:
        return None
    return sum(record["weight"] for record in records) / len(records)


def longest_delivery(records: Sequence[Parcel]) -> Parcel | None:
    """Повертає посилку з найбільшим ``days``.

    За рівного терміну обирається менший ``tracking``, тож результат не залежить
    від порядку рядків у файлі. Для порожнього набору — ``None``.
    """
    if not records:
        return None
    return min(records, key=lambda record: (-record["days"], record["tracking"]))


def summarize(
    records: Sequence[Parcel],
    *metrics: str,
    minimum_weight: float = 0.0,
    **labels: str,
) -> dict[str, object]:
    """Рахує посилки з вагою не менше ``minimum_weight`` і суми вибраних метрик.

    Args:
        records: перевірені записи.
        *metrics: назви числових полів (``weight``, ``days``); усередині — кортеж.
        minimum_weight: нижня межа ваги включно; типове значення 0.0 незмінне.
        **labels: підписи метрик у результаті, ключ — назва метрики; усередині — словник.

    Returns:
        Словник ``{"count": N, <підпис>: сума, ...}``. Якщо відбір порожній,
        суми відомих метрик дорівнюють 0.0.

    Raises:
        ValueError: невідома метрика або підпис для метрики, якої немає в ``metrics``.
    """
    unknown = [metric for metric in metrics if metric not in NUMERIC_FIELDS]
    if unknown:
        raise ValueError(f"Невідома метрика: {', '.join(unknown)}")
    stray = sorted(set(labels) - set(metrics))
    if stray:
        raise ValueError(f"Підпис для метрики, якої не запитано: {', '.join(stray)}")

    selected = [record for record in records if record["weight"] >= minimum_weight]
    result: dict[str, object] = {"count": len(selected)}
    for metric in metrics:
        result[labels.get(metric, metric)] = float(sum(record[metric] for record in selected))
    return result


def make_summary(records: Sequence[Parcel], minimum_weight: float = 1.0) -> Summary:
    """Збирає всі показники звіту варіанта 15 в один словник."""
    return Summary(
        count=len(records),
        average_weight=average_weight(records),
        longest=longest_delivery(records),
        in_transit=in_transit(records),
        count_by_city=count_by_city(records),
        cities=cities(records),
        minimum_weight=minimum_weight,
        heavy=summarize(
            records,
            "weight",
            "days",
            minimum_weight=minimum_weight,
            weight="weight_total",
            days="days_total",
        ),
    )
