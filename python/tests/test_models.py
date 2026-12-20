"""Тести об'єктної моделі: властивості, dataclass, спеціальні методи, підтипи, протокол."""

import dataclasses
import math

import pytest

from kzp_lab07.analysis import average_cost_by_city, most_expensive, total_cost
from kzp_lab07.models import (
    EXPRESS_MAX_DAYS,
    ExpressParcel,
    Parcel,
    RegularParcel,
    WeightTotals,
    make_parcel,
)


def regular(**changes: object) -> RegularParcel:
    """Звичайна посилка зі стандартними значеннями."""
    values: dict[str, object] = {
        "tracking": "UA-1",
        "weight": 2.0,
        "city": "Київ",
        "status": "in_transit",
        "days": 4,
    }
    values.update(changes)
    return RegularParcel(**values)  # type: ignore[arg-type]


# ---------- @property і setter ----------


@pytest.mark.parametrize("value", [0.01, 2, 100.5])
def test_weight_setter_accepts_positive(value: float) -> None:
    """Коректна й гранична (0.01) вага зберігається як float."""
    parcel = regular()
    parcel.weight = value
    assert parcel.weight == float(value)
    assert isinstance(parcel.weight, float)


@pytest.mark.parametrize("value", [0, -1.5, math.nan, math.inf, True, "2.5"])
def test_weight_setter_rejects_invalid(value: object) -> None:
    """Нуль, від'ємне, NaN, нескінченність, bool і текст відхиляються, стан не змінюється."""
    parcel = regular()
    with pytest.raises(ValueError, match="поле weight"):
        parcel.weight = value  # type: ignore[assignment]
    assert parcel.weight == 2.0


def test_days_setter_boundaries() -> None:
    """days = 0 — межа, яка допускається; -1 і дробове число — ні."""
    parcel = regular()
    parcel.days = 0
    assert parcel.days == 0
    with pytest.raises(ValueError, match="не може бути від'ємним"):
        parcel.days = -1
    with pytest.raises(ValueError, match="цілим числом"):
        parcel.days = 1.5  # type: ignore[assignment]
    assert parcel.days == 0


def test_status_setter_normalizes_and_validates() -> None:
    """Статус нормалізується; невідомий — помилка."""
    parcel = regular()
    parcel.status = "  DELIVERED "
    assert parcel.status == "delivered"
    assert not parcel.is_in_transit()
    with pytest.raises(ValueError, match="поле status має бути одним із"):
        parcel.status = "lost"


def test_tracking_and_city_are_read_only() -> None:
    """tracking і city не мають setter-а."""
    parcel = regular()
    with pytest.raises(AttributeError):
        parcel.tracking = "UA-2"  # type: ignore[misc]
    with pytest.raises(AttributeError):
        parcel.city = "Львів"  # type: ignore[misc]


def test_constructor_validates_through_properties() -> None:
    """Конструктор використовує ті самі перевірки, що й setter."""
    with pytest.raises(ValueError, match="поле weight"):
        regular(weight=0)
    with pytest.raises(ValueError, match="відсутнє значення поля city"):
        regular(city="  ")


def test_express_days_limit() -> None:
    """Експрес допускає 0–2 дні; 3 — помилка і в конструкторі, і в setter-і."""
    express = ExpressParcel("UA-1", 1.0, "Київ", "created", EXPRESS_MAX_DAYS)
    with pytest.raises(ValueError, match="не може перевищувати 2"):
        express.days = 3
    assert express.days == 2
    with pytest.raises(ValueError, match="не може перевищувати 2"):
        ExpressParcel("UA-1", 1.0, "Київ", "created", 3)


# ---------- спеціальні методи ----------


def test_str_and_repr() -> None:
    """str — для читача (формат звіту), repr — з підтипом і всіма полями."""
    parcel = RegularParcel("ua-7", 0.5, " Нова   Каховка ", "IN_TRANSIT", 3)
    assert str(parcel) == "UA-7 — Нова Каховка, 0.50 кг, 3 дн."
    assert repr(parcel) == (
        "RegularParcel(tracking='UA-7', weight=0.5, city='Нова Каховка', "
        "status='in_transit', days=3)"
    )


def test_equality_of_duplicates() -> None:
    """Дві окремо створені однакові посилки рівні; зміна поля робить їх різними."""
    first = regular()
    duplicate = regular()
    assert first == duplicate
    assert first is not duplicate
    duplicate.weight = 3.0
    assert first != duplicate


def test_equality_requires_same_subtype() -> None:
    """Однакові поля, але різні підтипи — не рівні."""
    assert RegularParcel("UA-1", 1.0, "Київ", "created", 2) != ExpressParcel(
        "UA-1", 1.0, "Київ", "created", 2
    )


def test_equality_with_other_type_is_not_implemented() -> None:
    """__eq__ повертає NotImplemented для чужого типу, тож == дає False."""
    parcel = regular()
    assert parcel.__eq__("UA-1") is NotImplemented
    assert parcel != "UA-1"


def test_parcels_are_unhashable() -> None:
    """Змінюваний об'єкт із власним __eq__ не можна покласти в множину."""
    with pytest.raises(TypeError):
        {regular()}  # noqa: B018


def test_sorting_by_key() -> None:
    """Впорядкування через key: за вартістю і за номером."""
    parcels = [regular(tracking="UA-2", weight=5.0), regular(tracking="UA-1", weight=1.0)]
    assert [p.tracking for p in sorted(parcels, key=lambda p: p.tracking)] == ["UA-1", "UA-2"]
    by_cost = sorted(parcels, key=lambda p: p.delivery_cost(), reverse=True)
    assert by_cost[0].tracking == "UA-2"


# ---------- підтипи й протокол ----------


def test_subtypes_have_different_formulas() -> None:
    """Однакові вага й термін — різна вартість у підтипів."""
    assert RegularParcel("UA-1", 2.0, "Київ", "created", 2).delivery_cost() == 66.0
    assert ExpressParcel("UA-1", 2.0, "Київ", "created", 2).delivery_cost() == 120.0


def test_cost_depends_on_days() -> None:
    """Звичайна дорожчає з терміном, експрес — дорожчає зі швидкістю."""
    assert regular(days=7).delivery_cost() > regular(days=1).delivery_cost()
    fast = ExpressParcel("UA-1", 1.0, "Київ", "created", 0).delivery_cost()
    slow = ExpressParcel("UA-1", 1.0, "Київ", "created", 2).delivery_cost()
    assert fast - slow == 50.0


def test_base_class_has_no_formula() -> None:
    """Базовий клас оголошує операцію, але не реалізує її."""
    with pytest.raises(NotImplementedError):
        Parcel("UA-1", 1.0, "Київ", "created", 1).delivery_cost()


def test_make_parcel_boundary() -> None:
    """Фабрика: 2 дні — експрес, 3 дні — звичайна."""
    assert type(make_parcel("UA-1", 1.0, "Київ", "created", 2)) is ExpressParcel
    assert type(make_parcel("UA-1", 1.0, "Київ", "created", 3)) is RegularParcel


class FakeParcel:
    """Не нащадок Parcel, але має все, що вимагає протокол CostedParcel."""

    def __init__(self, tracking: str, city: str, cost: float) -> None:
        """Створює об'єкт із фіксованою вартістю."""
        self.tracking = tracking
        self.city = city
        self._cost = cost

    def delivery_cost(self) -> float:
        """Повертає задану вартість."""
        return self._cost


def test_analysis_works_with_both_subtypes_and_duck_typed_object() -> None:
    """Функції вартості не перевіряють клас: працюють з обома підтипами й чужим об'єктом."""
    items = [
        RegularParcel("UA-1", 2.0, "Київ", "created", 4),  # 76.00
        ExpressParcel("UA-2", 1.0, "Київ", "created", 1),  # 130.00
        FakeParcel("X-1", "Львів", 10.0),
    ]
    assert total_cost(items) == pytest.approx(216.0)
    assert most_expensive(items).tracking == "UA-2"
    assert average_cost_by_city(items) == {"Київ": pytest.approx(103.0), "Львів": 10.0}


def test_cost_functions_on_empty_input() -> None:
    """Порожній вхід: сума 0, найдорожчої немає, словник порожній."""
    assert total_cost([]) == 0
    assert most_expensive([]) is None
    assert average_cost_by_city([]) == {}


# ---------- dataclass ----------


def test_dataclass_is_frozen_and_comparable() -> None:
    """frozen=True забороняє зміну; __eq__ і __repr__ згенеровано автоматично."""
    totals = WeightTotals(5, 24.2, 21.0)
    assert totals == WeightTotals(5, 24.2, 21.0)
    assert repr(totals) == "WeightTotals(count=5, weight_total=24.2, days_total=21.0)"
    with pytest.raises(dataclasses.FrozenInstanceError):
        totals.count = 6  # type: ignore[misc]
