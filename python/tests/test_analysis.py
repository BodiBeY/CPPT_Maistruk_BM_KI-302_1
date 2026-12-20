"""Тести функцій аналізу над об'єктами."""

import pytest
from conftest import DATA_DIR

from kzp_lab07.analysis import (
    average_weight,
    cities,
    count_by_city,
    in_transit,
    longest_delivery,
    make_summary,
    summarize,
)
from kzp_lab07.loader import load_records
from kzp_lab07.models import Parcel, WeightTotals, make_parcel


def parcel(tracking: str, weight: float, city: str, status: str, days: int) -> Parcel:
    """Створює посилку потрібного підтипу для тесту."""
    return make_parcel(tracking, weight, city, status, days)


RECORDS = load_records(DATA_DIR / "parcels.csv")


def test_in_transit_filter() -> None:
    """Відбір за статусом зберігає порядок входу."""
    assert [p.tracking for p in in_transit(RECORDS)] == [
        "UA-3001",
        "UA-3003",
        "UA-3005",
        "UA-3007",
    ]


def test_in_transit_can_be_empty() -> None:
    """Набір без посилок у дорозі дає порожній відбір."""
    records = [parcel("A", 1.0, "Київ", "delivered", 1), parcel("B", 1.0, "Київ", "created", 1)]
    assert in_transit(records) == []


def test_cities_are_unique() -> None:
    """Множина міст прибирає дублі (Львів і Одеса по двічі)."""
    assert cities(RECORDS) == {"Дніпро", "Київ, Оболонь", "Львів", "Одеса", "Харків"}


def test_count_by_city_sorted() -> None:
    """Кількість за містом, ключі впорядковано."""
    result = count_by_city(RECORDS)
    assert result == {"Дніпро": 1, "Київ, Оболонь": 1, "Львів": 2, "Одеса": 2, "Харків": 1}
    assert list(result) == sorted(result)


def test_count_by_city_ignores_input_order() -> None:
    """Порядок рядків на вході не змінює словник і порядок ключів."""
    assert list(count_by_city(list(reversed(RECORDS)))) == list(count_by_city(RECORDS))


def test_average_weight() -> None:
    """Середня вага контрольного набору: 24.96 / 7."""
    assert average_weight(RECORDS) == pytest.approx(24.96 / 7)
    assert average_weight([]) is None


def test_longest_delivery_tie_picks_smaller_tracking() -> None:
    """UA-3005 і UA-3006 мають по 7 днів — обирається менший номер."""
    result = longest_delivery(RECORDS)
    assert result is not None
    assert result.tracking == "UA-3005"
    assert longest_delivery(list(reversed(RECORDS))).tracking == "UA-3005"
    assert longest_delivery([]) is None


def test_single_record() -> None:
    """Один запис: він же середній і найдовший."""
    one = [parcel("A", 2.0, "Київ", "in_transit", 4)]
    assert average_weight(one) == 2.0
    assert longest_delivery(one) == one[0]
    assert count_by_city(one) == {"Київ": 1}


def test_summarize_args_defaults_kwargs() -> None:
    """*metrics, типова межа ваги та підписи через **labels."""
    result = summarize(RECORDS, "weight", "days", weight="Вага", days="Дні")
    assert result["count"] == 7
    assert result["Вага"] == pytest.approx(24.96)
    assert result["Дні"] == 25.0


def test_summarize_minimum_weight() -> None:
    """Межа ваги включна: 1.10 кг проходить при minimum_weight=1.1."""
    result = summarize(RECORDS, "weight", minimum_weight=1.1)
    assert result == {"count": 5, "weight": pytest.approx(24.2)}


def test_summarize_without_metrics() -> None:
    """Без метрик — лише кількість."""
    assert summarize(RECORDS) == {"count": 7}


def test_summarize_empty_selection_gives_zero() -> None:
    """Усе відсіяно: відомі метрики дорівнюють 0.0."""
    assert summarize(RECORDS, "weight", "days", minimum_weight=100.0) == {
        "count": 0,
        "weight": 0.0,
        "days": 0.0,
    }


def test_summarize_rejects_unknown_metric() -> None:
    """Невідома метрика — явна помилка, а не неповний звіт."""
    with pytest.raises(ValueError, match="Невідома метрика: city"):
        summarize(RECORDS, "city")


def test_summarize_rejects_stray_label() -> None:
    """Підпис для незапитаної метрики — помилка."""
    with pytest.raises(ValueError, match="Підпис для метрики, якої не запитано: days"):
        summarize(RECORDS, "weight", days="Дні")


def test_summarize_does_not_mutate_input() -> None:
    """Функції аналізу не змінюють список записів."""
    records = list(RECORDS)
    snapshot = [repr(record) for record in records]
    make_summary(records)
    assert [repr(record) for record in records] == snapshot


def test_make_summary_empty() -> None:
    """Порожній вхід дає нульові й порожні показники."""
    summary = make_summary([])
    assert summary.count == 0
    assert summary.average_weight is None
    assert summary.longest is None
    assert summary.in_transit == ()
    assert summary.count_by_city == ()
    assert summary.cities == ()
    assert summary.heavy == WeightTotals(0, 0.0, 0.0)
    assert summary.count_by_kind == ()
    assert summary.total_cost == 0
    assert summary.most_expensive is None
    assert summary.average_cost_by_city == ()
