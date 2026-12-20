"""Формування й запис текстового звіту."""

from pathlib import Path

from .analysis import Summary
from .loader import Parcel

#: Позначка для порожнього значення.
DASH = "—"


def format_report(summary: Summary, source_name: str) -> str:
    """Форматує підсумок у детермінований текст із роздільником ``\\n``.

    Порядок рядків фіксований, міста відсортовано, числа мають два знаки після крапки.
    У звіт потрапляє лише ім'я вхідного файла, тому текст однаковий на всіх ОС.
    """
    average = summary["average_weight"]
    transit = summary["in_transit"]
    city_set = summary["cities"]
    heavy = summary["heavy"]

    lines = [
        "Звіт: доставлення посилок (варіант 15)",
        f"Вхідний файл: {source_name}",
        f"Записів: {summary['count']}",
        f"Середня вага, кг: {DASH if average is None else f'{average:.2f}'}",
        f"Найдовша доставка: {_describe_longest(summary['longest'])}",
        f"У дорозі (status = in_transit): {len(transit)}",
    ]
    lines += [
        f"  {p['tracking']} — {p['city']}, {p['weight']:.2f} кг, {p['days']} дн." for p in transit
    ] or [f"  {DASH}"]
    lines.append("Кількість за містом:")
    lines += [f"  {city}: {count}" for city, count in summary["count_by_city"].items()] or [
        f"  {DASH}"
    ]
    # Місто може містити кому, тому для переліку обрано роздільник «; ».
    lines.append(f"Міста ({len(city_set)}): {'; '.join(sorted(city_set)) or DASH}")
    lines.append(
        f"Посилки від {summary['minimum_weight']:.2f} кг: {heavy['count']}; "
        f"сумарна вага, кг: {heavy['weight_total']:.2f}; сумарні дні: {heavy['days_total']:.0f}"
    )
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Створює батьківський каталог і записує звіт у UTF-8 з ``\\n``.

    Raises:
        OSError: якщо файл неможливо записати (каталог, немає прав тощо).
    """
    path.parent.mkdir(parents=True, exist_ok=True)
    # with закриває файл навіть тоді, коли write кидає виняток.
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)


def _describe_longest(parcel: Parcel | None) -> str:
    """Описує найдовшу доставку або повертає прочерк."""
    if parcel is None:
        return DASH
    return f"{parcel['tracking']} — {parcel['days']} дн. ({parcel['city']})"
