"""Читання CSV і перетворення рядків на типізовані записи."""

import csv
import math
from collections.abc import Iterable
from pathlib import Path
from typing import TypedDict

from .errors import DataError

#: Обов'язкові стовпці у порядку заголовка варіанта 15.
FIELDS: tuple[str, ...] = ("tracking", "weight", "city", "status", "days")

#: Допустимі статуси після нормалізації (обрізання пробілів і нижній регістр).
STATUSES: frozenset[str] = frozenset({"created", "in_transit", "delivered"})


class Parcel(TypedDict):
    """Запис посилки з уже перетвореними типами."""

    tracking: str
    weight: float
    city: str
    status: str
    days: int


def load_records(path: Path) -> list[Parcel]:
    """Читає CSV-файл у UTF-8 і повертає перевірені записи у порядку файла.

    Файл лише із заголовком дає порожній список. Файл без заголовка (порожній)
    відхиляється, бо неможливо перевірити стовпці.

    Raises:
        DataError: файл неможливо прочитати, заголовок або значення некоректні.
    """
    try:
        # newline="" передає роздільники рядків модулю csv: поле в лапках може містити \n.
        with path.open("r", encoding="utf-8", newline="") as source:
            return parse_rows(source)
    except OSError as error:
        raise DataError(f"Не вдалося прочитати файл: {path}") from error
    except UnicodeDecodeError as error:
        raise DataError(f"Файл не в кодуванні UTF-8: {path}") from error


def parse_rows(lines: Iterable[str]) -> list[Parcel]:
    """Розбирає CSV-текст (ітератор рядків) і перевіряє кожен запис.

    Номер запису рахується від заголовка: заголовок — рядок 1, перший запис — рядок 2.

    Raises:
        DataError: порожній вхід, неправильний заголовок, відсутнє чи хибне значення,
            дубльований ``tracking``.
    """
    reader = csv.DictReader(lines)
    if reader.fieldnames is None:
        raise DataError("CSV порожній: немає рядка заголовка")
    check_header(reader.fieldnames)

    records: list[Parcel] = []
    first_seen: dict[str, int] = {}
    for row_number, row in enumerate(reader, start=2):
        record = parse_row(row, row_number)
        tracking = record["tracking"]
        if tracking in first_seen:
            raise DataError(
                f"Рядок {row_number}: tracking '{tracking}' уже є в рядку {first_seen[tracking]}"
            )
        first_seen[tracking] = row_number
        records.append(record)
    return records


def check_header(fieldnames: Iterable[str]) -> None:
    """Перевіряє, що заголовок містить рівно стовпці :data:`FIELDS`.

    Raises:
        DataError: якщо стовпця бракує або є зайвий.
    """
    present = {name.strip() for name in fieldnames}
    missing = [name for name in FIELDS if name not in present]
    if missing:
        raise DataError(f"Заголовок CSV: відсутні стовпці {', '.join(missing)}")
    extra = sorted(present - set(FIELDS))
    if extra:
        raise DataError(f"Заголовок CSV: невідомі стовпці {', '.join(extra)}")


def parse_row(row: dict[str | None, str | None], row_number: int) -> Parcel:
    """Перетворює один рядок ``DictReader`` на :class:`Parcel`.

    Raises:
        DataError: зайві або відсутні значення, хибне число, недопустимий статус.
    """
    # DictReader кладе зайві значення під ключ None, а відсутні заповнює None.
    if row.get(None):
        raise DataError(f"Рядок {row_number}: зайві значення {row[None]}")
    values = {name: _required(row, name, row_number) for name in FIELDS}

    tracking = values["tracking"].upper()
    city = " ".join(values["city"].split())
    status = values["status"].lower()
    if status not in STATUSES:
        allowed = ", ".join(sorted(STATUSES))
        raise DataError(
            f"Рядок {row_number}: поле status має бути одним із {allowed}, отримано '{status}'"
        )
    weight = _parse_float(values["weight"], "weight", row_number)
    if not math.isfinite(weight) or weight <= 0:
        raise DataError(f"Рядок {row_number}: поле weight має бути більшим за 0, отримано {weight}")
    days = _parse_int(values["days"], "days", row_number)
    if days < 0:
        raise DataError(f"Рядок {row_number}: поле days не може бути від'ємним, отримано {days}")
    return Parcel(tracking=tracking, weight=weight, city=city, status=status, days=days)


def _required(row: dict[str | None, str | None], name: str, row_number: int) -> str:
    """Повертає обрізане непорожнє значення поля або кидає DataError."""
    raw = row.get(name)
    if raw is None or not raw.strip():
        raise DataError(f"Рядок {row_number}: відсутнє значення поля {name}")
    return raw.strip()


def _parse_float(text: str, field: str, row_number: int) -> float:
    """Перетворює текст на float; першопричина зберігається через ``from``."""
    try:
        return float(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле {field} має бути числом, отримано '{text}'"
        ) from error


def _parse_int(text: str, field: str, row_number: int) -> int:
    """Перетворює текст на int; першопричина зберігається через ``from``."""
    try:
        return int(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле {field} має бути цілим числом, отримано '{text}'"
        ) from error
