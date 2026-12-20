"""Об'єктна модель посилок: базовий клас, два підтипи, протокол і підсумок."""

import math
from dataclasses import dataclass
from typing import ClassVar, Protocol

#: Допустимі статуси після нормалізації (обрізання пробілів і нижній регістр).
STATUSES: frozenset[str] = frozenset({"created", "in_transit", "delivered"})

#: Найбільший термін, за якого посилка вважається експрес-доставленням.
EXPRESS_MAX_DAYS = 2


class CostedParcel(Protocol):
    """Протокол того, що потрібно аналізу вартості: місто, номер і ``delivery_cost()``.

    Будь-який об'єкт із такими властивостями та методом підходить для
    функцій аналізу вартості, незалежно від класу.
    """

    @property
    def tracking(self) -> str:
        """Номер посилки."""
        ...

    @property
    def city(self) -> str:
        """Місто призначення."""
        ...

    def delivery_cost(self) -> float:
        """Вартість доставлення, грн."""
        ...


class Parcel:
    """Базова посилка зі спільним перевіреним станом.

    Інваріанти: ``tracking`` і ``city`` непорожні, ``weight`` скінченна і більша
    за 0, ``days`` — ціле не менше 0, ``status`` — один із :data:`STATUSES`.
    ``tracking`` і ``city`` задаються лише під час створення; ``weight``,
    ``days`` і ``status`` можна змінювати через setter із перевіркою.
    """

    #: Підпис виду доставлення для звіту; підтипи перевизначають.
    KIND: ClassVar[str] = "базова"

    def __init__(self, tracking: str, weight: float, city: str, status: str, days: int) -> None:
        """Створює посилку й перевіряє всі поля через властивості.

        Raises:
            ValueError: порушено інваріант будь-якого поля.
        """
        self._tracking = _require_text(tracking, "tracking").upper()
        self._city = " ".join(_require_text(city, "city").split())
        self.weight = weight
        self.status = status
        self.days = days

    # ---------- властивості ----------

    @property
    def tracking(self) -> str:
        """Номер посилки у верхньому регістрі (лише читання)."""
        return self._tracking

    @property
    def city(self) -> str:
        """Місто призначення без зайвих пробілів (лише читання)."""
        return self._city

    @property
    def weight(self) -> float:
        """Вага, кг."""
        return self._weight

    @weight.setter
    def weight(self, value: float) -> None:
        """Встановлює вагу: скінченне число більше за 0."""
        # bool є підкласом int, але вага True/False — помилка даних.
        if isinstance(value, bool) or not isinstance(value, int | float):
            raise ValueError(f"поле weight має бути числом, отримано {value!r}")
        if not math.isfinite(value) or value <= 0:
            raise ValueError(f"поле weight має бути більшим за 0, отримано {float(value)}")
        # Запис у внутрішнє поле: self.weight = ... викликав би setter рекурсивно.
        self._weight = float(value)

    @property
    def days(self) -> int:
        """Термін доставлення, дн."""
        return self._days

    @days.setter
    def days(self, value: int) -> None:
        """Встановлює термін: ціле число не менше 0; підтип може звузити межі."""
        if isinstance(value, bool) or not isinstance(value, int):
            raise ValueError(f"поле days має бути цілим числом, отримано {value!r}")
        if value < 0:
            raise ValueError(f"поле days не може бути від'ємним, отримано {value}")
        self._check_days(value)
        self._days = value

    @property
    def status(self) -> str:
        """Статус: ``created``, ``in_transit`` або ``delivered``."""
        return self._status

    @status.setter
    def status(self, value: str) -> None:
        """Встановлює статус після нормалізації регістру й пробілів."""
        normalized = str(value).strip().lower()
        if normalized not in STATUSES:
            allowed = ", ".join(sorted(STATUSES))
            raise ValueError(f"поле status має бути одним із {allowed}, отримано '{normalized}'")
        self._status = normalized

    @property
    def kind(self) -> str:
        """Підпис виду доставлення підтипу."""
        return self.KIND

    # ---------- поведінка ----------

    def is_in_transit(self) -> bool:
        """Повідомляє, чи посилка в дорозі."""
        return self._status == "in_transit"

    def delivery_cost(self) -> float:
        """Вартість доставлення, грн; формула належить підтипу."""
        raise NotImplementedError(f"{type(self).__name__} не визначає delivery_cost()")

    def _check_days(self, value: int) -> None:
        """Додаткова перевірка терміну для підтипу; базовий клас нічого не звужує."""

    # ---------- спеціальні методи ----------

    def __str__(self) -> str:
        """Рядок для читача — той самий формат, що в розділі «У дорозі» звіту."""
        return f"{self._tracking} — {self._city}, {self._weight:.2f} кг, {self._days} дн."

    def __repr__(self) -> str:
        """Діагностичне подання, з якого видно підтип і всі поля."""
        return (
            f"{type(self).__name__}(tracking={self._tracking!r}, weight={self._weight!r}, "
            f"city={self._city!r}, status={self._status!r}, days={self._days!r})"
        )

    def __eq__(self, other: object) -> bool:
        """Рівні посилки одного підтипу з однаковими значеннями всіх полів."""
        if not isinstance(other, Parcel):
            return NotImplemented
        return type(self) is type(other) and self._state() == other._state()

    # Змінюваний об'єкт із власним __eq__ не має бути ключем словника чи елементом множини.
    __hash__ = None  # type: ignore[assignment]

    def _state(self) -> tuple[str, float, str, str, int]:
        """Кортеж стану для порівняння."""
        return (self._tracking, self._weight, self._city, self._status, self._days)


class RegularParcel(Parcel):
    """Звичайне доставлення: базова ставка, вага й щоденна ставка за термін."""

    KIND: ClassVar[str] = "звичайна"
    BASE: ClassVar[float] = 40.0
    PER_KG: ClassVar[float] = 8.0
    PER_DAY: ClassVar[float] = 5.0

    def delivery_cost(self) -> float:
        """40 + 8 · вага + 5 · дні: що довша доставка, то дорожча обробка."""
        return self.BASE + self.PER_KG * self.weight + self.PER_DAY * self.days


class ExpressParcel(Parcel):
    """Експрес-доставлення: термін до :data:`EXPRESS_MAX_DAYS` днів, надбавка за швидкість."""

    KIND: ClassVar[str] = "експрес"
    BASE: ClassVar[float] = 90.0
    PER_KG: ClassVar[float] = 15.0
    SPEED_FEE: ClassVar[float] = 25.0

    def delivery_cost(self) -> float:
        """90 + 15 · вага + 25 · (2 − дні): що швидше, то дорожче."""
        return (
            self.BASE + self.PER_KG * self.weight + self.SPEED_FEE * (EXPRESS_MAX_DAYS - self.days)
        )

    def _check_days(self, value: int) -> None:
        """Експрес не може тривати довше :data:`EXPRESS_MAX_DAYS` днів."""
        if value > EXPRESS_MAX_DAYS:
            raise ValueError(
                f"поле days для експрес-доставлення не може перевищувати {EXPRESS_MAX_DAYS}, "
                f"отримано {value}"
            )


def make_parcel(tracking: str, weight: float, city: str, status: str, days: int) -> Parcel:
    """Створює підтип за терміном: до 2 днів включно — експрес, інакше звичайна.

    Це єдине місце, де вибирається клас; далі код працює через спільні методи.
    """
    subtype = ExpressParcel if days <= EXPRESS_MAX_DAYS else RegularParcel
    return subtype(tracking, weight, city, status, days)


@dataclass(frozen=True)
class WeightTotals:
    """Незмінний результат відбору за вагою: кількість, сумарна вага й дні."""

    count: int
    weight_total: float
    days_total: float


@dataclass(frozen=True)
class ReportSummary:
    """Незмінний підсумок усіх показників звіту.

    Колекції подано кортежами, щоб значення не можна було змінити після обчислення.
    """

    count: int
    average_weight: float | None
    longest: Parcel | None
    in_transit: tuple[Parcel, ...]
    count_by_city: tuple[tuple[str, int], ...]
    cities: tuple[str, ...]
    minimum_weight: float
    heavy: WeightTotals
    count_by_kind: tuple[tuple[str, int], ...]
    total_cost: float
    most_expensive: Parcel | None
    average_cost_by_city: tuple[tuple[str, float], ...]


def _require_text(value: str, field: str) -> str:
    """Повертає обрізаний непорожній рядок або кидає ValueError."""
    if not isinstance(value, str) or not value.strip():
        raise ValueError(f"відсутнє значення поля {field}")
    return value.strip()
