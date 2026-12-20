"""Обчислення над об'єктами посилок.

Функції не перевіряють конкретний підтип: вони викликають спільні властивості
й методи (``weight``, ``days``, ``city``, ``kind``, ``delivery_cost()``).
"""

from collections.abc import Sequence

from .models import CostedParcel, Parcel, ReportSummary, WeightTotals

#: Числові властивості, які можна передати як метрики в :func:`summarize`.
NUMERIC_FIELDS: frozenset[str] = frozenset({"weight", "days"})


def by_tracking(parcel: Parcel) -> str:
    """Ключ сортування за номером посилки."""
    return parcel.tracking


def in_transit(parcels: Sequence[Parcel]) -> list[Parcel]:
    """Повертає посилки в дорозі у порядку входу."""
    return [parcel for parcel in parcels if parcel.is_in_transit()]


def cities(parcels: Sequence[CostedParcel]) -> set[str]:
    """Повертає множину міст."""
    return {parcel.city for parcel in parcels}


def count_by_city(parcels: Sequence[Parcel]) -> dict[str, int]:
    """Рахує посилки за містом; ключі впорядковано за кодами символів."""
    return {
        city: sum(1 for parcel in parcels if parcel.city == city)
        for city in sorted(cities(parcels))
    }


def average_weight(parcels: Sequence[Parcel]) -> float | None:
    """Середня вага або ``None`` для порожнього набору."""
    if not parcels:
        return None
    return sum(parcel.weight for parcel in parcels) / len(parcels)


def longest_delivery(parcels: Sequence[Parcel]) -> Parcel | None:
    """Посилка з найбільшим ``days``; за нічиєї — менший ``tracking``."""
    return min(parcels, key=lambda parcel: (-parcel.days, parcel.tracking), default=None)


def summarize(
    parcels: Sequence[Parcel],
    *metrics: str,
    minimum_weight: float = 0.0,
    **labels: str,
) -> dict[str, object]:
    """Рахує посилки з вагою не менше ``minimum_weight`` і суми вибраних метрик.

    Raises:
        ValueError: невідома метрика або підпис для метрики, якої немає в ``metrics``.
    """
    unknown = [metric for metric in metrics if metric not in NUMERIC_FIELDS]
    if unknown:
        raise ValueError(f"Невідома метрика: {', '.join(unknown)}")
    stray = sorted(set(labels) - set(metrics))
    if stray:
        raise ValueError(f"Підпис для метрики, якої не запитано: {', '.join(stray)}")

    selected = [parcel for parcel in parcels if parcel.weight >= minimum_weight]
    result: dict[str, object] = {"count": len(selected)}
    for metric in metrics:
        result[labels.get(metric, metric)] = float(
            sum(getattr(parcel, metric) for parcel in selected)
        )
    return result


def count_by_kind(parcels: Sequence[Parcel]) -> dict[str, int]:
    """Рахує посилки за підписом виду (``kind`` визначає сам підтип)."""
    return {
        kind: sum(1 for parcel in parcels if parcel.kind == kind)
        for kind in sorted({parcel.kind for parcel in parcels})
    }


def total_cost(parcels: Sequence[CostedParcel]) -> float:
    """Сумарна вартість доставлення; кожен об'єкт рахує свою формулу сам."""
    return sum(parcel.delivery_cost() for parcel in parcels)


def most_expensive(parcels: Sequence[CostedParcel]) -> CostedParcel | None:
    """Найдорожче доставлення; за рівної ціни — менший ``tracking``."""
    return min(parcels, key=lambda parcel: (-parcel.delivery_cost(), parcel.tracking), default=None)


def average_cost_by_city(parcels: Sequence[CostedParcel]) -> dict[str, float]:
    """Середня вартість доставлення за містом (підсумок варіанта 15), ключі впорядковано."""
    result: dict[str, float] = {}
    for city in sorted(cities(parcels)):
        costs = [parcel.delivery_cost() for parcel in parcels if parcel.city == city]
        result[city] = sum(costs) / len(costs)
    return result


def make_summary(parcels: Sequence[Parcel], minimum_weight: float = 1.0) -> ReportSummary:
    """Збирає всі показники звіту в незмінний :class:`ReportSummary`."""
    heavy = summarize(
        parcels,
        "weight",
        "days",
        minimum_weight=minimum_weight,
        weight="weight_total",
        days="days_total",
    )
    return ReportSummary(
        count=len(parcels),
        average_weight=average_weight(parcels),
        longest=longest_delivery(parcels),
        in_transit=tuple(in_transit(parcels)),
        count_by_city=tuple(count_by_city(parcels).items()),
        cities=tuple(sorted(cities(parcels))),
        minimum_weight=minimum_weight,
        heavy=WeightTotals(
            count=int(heavy["count"]),
            weight_total=float(heavy["weight_total"]),
            days_total=float(heavy["days_total"]),
        ),
        count_by_kind=tuple(count_by_kind(parcels).items()),
        total_cost=total_cost(parcels),
        most_expensive=most_expensive(parcels),
        average_cost_by_city=tuple(average_cost_by_city(parcels).items()),
    )
