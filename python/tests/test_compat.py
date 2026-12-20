"""Сумісність із лабораторною роботою № 6: той самий CSV — той самий звіт і ті самі числа."""

import csv
from pathlib import Path

import pytest
from conftest import DATA_DIR

from kzp_lab07.analysis import (
    average_weight,
    count_by_city,
    in_transit,
    longest_delivery,
    make_summary,
)
from kzp_lab07.loader import load_records
from kzp_lab07.reporting import format_lab06_part, format_report

#: Звіт, збережений із версії py-v1.0.0 (словникова модель) для data/parcels.csv.
LAB06_REPORT = Path(__file__).resolve().parent / "data" / "lab06-report.txt"


def dict_records() -> list[dict[str, object]]:
    """Словникова модель лаби № 6 у мінімальному вигляді — лише для порівняння результатів."""
    with (DATA_DIR / "parcels.csv").open(encoding="utf-8", newline="") as source:
        return [
            {
                "tracking": row["tracking"].strip().upper(),
                "weight": float(row["weight"]),
                "city": " ".join(row["city"].split()),
                "status": row["status"].strip().lower(),
                "days": int(row["days"]),
            }
            for row in csv.DictReader(source)
        ]


def test_report_prefix_equals_lab06_report() -> None:
    """Перші 18 рядків нового звіту побайтово збігаються зі звітом лаби № 6."""
    parcels = load_records(DATA_DIR / "parcels.csv")
    expected = LAB06_REPORT.read_text(encoding="utf-8")
    report = format_report(make_summary(parcels), "parcels.csv")

    assert format_lab06_part(make_summary(parcels), "parcels.csv") == expected
    assert report.startswith(expected)
    assert len(expected.splitlines()) == 18


def test_object_and_dict_models_agree() -> None:
    """Ті самі показники для словників і об'єктів."""
    rows = dict_records()
    parcels = load_records(DATA_DIR / "parcels.csv")

    assert [p.tracking for p in in_transit(parcels)] == [
        row["tracking"] for row in rows if row["status"] == "in_transit"
    ]
    assert average_weight(parcels) == pytest.approx(
        sum(row["weight"] for row in rows) / len(rows)  # type: ignore[misc]
    )
    expected_counts = {
        city: sum(1 for row in rows if row["city"] == city)
        for city in sorted({str(row["city"]) for row in rows})
    }
    assert count_by_city(parcels) == expected_counts
    # Те саме правило, що в лабі № 6: найбільший days, за нічиєї менший tracking.
    longest = min(rows, key=lambda row: (-int(row["days"]), str(row["tracking"])))
    assert longest_delivery(parcels).tracking == longest["tracking"]
