"""Читання CSV і перетворення рядків на об'єкти :class:`~kzp_lab07.models.Parcel`."""

import csv
from collections.abc import Iterable
from pathlib import Path

from .errors import DataError
from .models import Parcel, make_parcel

#: Обов'язкові стовпці у порядку заголовка варіанта 15 (не змінились з лаби № 6).
FIELDS: tuple[str, ...] = ("tracking", "weight", "city", "status", "days")


def load_records(path: Path) -> list[Parcel]:
    """Читає CSV-файл у UTF-8 і повертає перевірені посилки у порядку файла.

    Файл лише із заголовком дає порожній список; порожній файл (без заголовка)
    відхиляється.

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
    """Розбирає CSV і створює об'єкти; номер запису рахується від заголовка (рядок 1).

    Raises:
        DataError: порожній вхід, неправильний заголовок, відсутнє чи хибне значення,
            дубльований ``tracking``.
    """
    reader = csv.DictReader(lines)
    if reader.fieldnames is None:
        raise DataError("CSV порожній: немає рядка заголовка")
    check_header(reader.fieldnames)

    parcels: list[Parcel] = []
    first_seen: dict[str, int] = {}
    for row_number, row in enumerate(reader, start=2):
        parcel = build_parcel(row, row_number)
        if parcel.tracking in first_seen:
            raise DataError(
                f"Рядок {row_number}: tracking '{parcel.tracking}' уже є в рядку "
                f"{first_seen[parcel.tracking]}"
            )
        first_seen[parcel.tracking] = row_number
        parcels.append(parcel)
    return parcels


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


def build_parcel(row: dict[str | None, str | None], row_number: int) -> Parcel:
    """Перетворює рядок ``DictReader`` на посилку потрібного підтипу.

    Текст перетворюється на числа тут, а інваріанти перевіряє сама модель;
    її ``ValueError`` загортається в :class:`DataError` з номером рядка.

    Raises:
        DataError: зайві або відсутні значення, хибне число, порушений інваріант.
    """
    # DictReader кладе зайві значення під ключ None, а відсутні заповнює None.
    if row.get(None):
        raise DataError(f"Рядок {row_number}: зайві значення {row[None]}")
    values = {name: _required(row, name, row_number) for name in FIELDS}
    weight = _parse_float(values["weight"], "weight", row_number)
    days = _parse_int(values["days"], "days", row_number)
    try:
        return make_parcel(values["tracking"], weight, values["city"], values["status"], days)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: {error}") from error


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
