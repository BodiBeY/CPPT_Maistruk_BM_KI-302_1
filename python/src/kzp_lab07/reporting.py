"""Формування й запис текстового звіту."""

from pathlib import Path

from .models import Parcel, ReportSummary

#: Позначка для порожнього значення.
DASH = "—"


def format_report(summary: ReportSummary, source_name: str) -> str:
    """Форматує підсумок у детермінований текст із роздільником ``\\n``.

    Перші 18 рядків збігаються зі звітом лабораторної роботи № 6; нові показники
    (вартість доставлення) додано в кінець, щоб старий формат не змінився.
    """
    return format_lab06_part(summary, source_name) + format_cost_part(summary)


def format_lab06_part(summary: ReportSummary, source_name: str) -> str:
    """Частина звіту у форматі лабораторної роботи № 6."""
    average = summary.average_weight
    heavy = summary.heavy
    lines = [
        "Звіт: доставлення посилок (варіант 15)",
        f"Вхідний файл: {source_name}",
        f"Записів: {summary.count}",
        f"Середня вага, кг: {DASH if average is None else f'{average:.2f}'}",
        f"Найдовша доставка: {_describe_longest(summary.longest)}",
        f"У дорозі (status = in_transit): {len(summary.in_transit)}",
    ]
    # str(parcel) дає рядок «UA-… — місто, вага, дні» — той самий формат, що в лабі № 6.
    lines += [f"  {parcel}" for parcel in summary.in_transit] or [f"  {DASH}"]
    lines.append("Кількість за містом:")
    lines += [f"  {city}: {count}" for city, count in summary.count_by_city] or [f"  {DASH}"]
    # Місто може містити кому, тому для переліку обрано роздільник «; ».
    lines.append(f"Міста ({len(summary.cities)}): {'; '.join(summary.cities) or DASH}")
    lines.append(
        f"Посилки від {summary.minimum_weight:.2f} кг: {heavy.count}; "
        f"сумарна вага, кг: {heavy.weight_total:.2f}; сумарні дні: {heavy.days_total:.0f}"
    )
    return "\n".join(lines) + "\n"


def format_cost_part(summary: ReportSummary) -> str:
    """Нова частина звіту: вартість доставлення (лабораторна робота № 7)."""
    kinds = "; ".join(f"{kind}: {count}" for kind, count in summary.count_by_kind)
    lines = [
        "Вартість доставлення, грн (delivery_cost):",
        f"  за видом: {kinds or DASH}",
        f"  загальна: {summary.total_cost:.2f}",
        f"  найдорожча: {_describe_most_expensive(summary.most_expensive)}",
        "Середня вартість за містом, грн:",
    ]
    lines += [f"  {city}: {cost:.2f}" for city, cost in summary.average_cost_by_city] or [
        f"  {DASH}"
    ]
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Створює батьківський каталог і записує звіт у UTF-8 з ``\\n``.

    Raises:
        OSError: якщо файл неможливо записати.
    """
    path.parent.mkdir(parents=True, exist_ok=True)
    # with закриває файл навіть тоді, коли write кидає виняток.
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)


def _describe_longest(parcel: Parcel | None) -> str:
    """Описує найдовшу доставку або повертає прочерк."""
    if parcel is None:
        return DASH
    return f"{parcel.tracking} — {parcel.days} дн. ({parcel.city})"


def _describe_most_expensive(parcel: Parcel | None) -> str:
    """Описує найдорожче доставлення або повертає прочерк."""
    if parcel is None:
        return DASH
    return f"{parcel.tracking} — {parcel.delivery_cost():.2f} ({parcel.kind})"
