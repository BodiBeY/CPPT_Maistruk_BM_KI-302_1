"""Тести формування й запису звіту."""

from pathlib import Path

import pytest
from conftest import DATA_DIR

from kzp_lab07.analysis import make_summary
from kzp_lab07.loader import load_records
from kzp_lab07.reporting import format_report, write_report

EXPECTED = """Звіт: доставлення посилок (варіант 15)
Вхідний файл: parcels.csv
Записів: 7
Середня вага, кг: 3.57
Найдовша доставка: UA-3005 — 7 дн. (Дніпро)
У дорозі (status = in_transit): 4
  UA-3001 — Львів, 2.50 кг, 2 дн.
  UA-3003 — Одеса, 12.40 кг, 5 дн.
  UA-3005 — Дніпро, 1.10 кг, 7 дн.
  UA-3007 — Харків, 0.01 кг, 3 дн.
Кількість за містом:
  Дніпро: 1
  Київ, Оболонь: 1
  Львів: 2
  Одеса: 2
  Харків: 1
Міста (5): Дніпро; Київ, Оболонь; Львів; Одеса; Харків
Посилки від 1.00 кг: 5; сумарна вага, кг: 24.20; сумарні дні: 21
Вартість доставлення, грн (delivery_cost):
  за видом: експрес: 3; звичайна: 4
  загальна: 873.83
  найдорожча: UA-3004 — 218.00 (експрес)
Середня вартість за містом, грн:
  Дніпро: 83.80
  Київ, Оболонь: 126.25
  Львів: 172.75
  Одеса: 131.60
  Харків: 55.08
"""

EXPECTED_EMPTY = """Звіт: доставлення посилок (варіант 15)
Вхідний файл: empty.csv
Записів: 0
Середня вага, кг: —
Найдовша доставка: —
У дорозі (status = in_transit): 0
  —
Кількість за містом:
  —
Міста (0): —
Посилки від 1.00 кг: 0; сумарна вага, кг: 0.00; сумарні дні: 0
Вартість доставлення, грн (delivery_cost):
  за видом: —
  загальна: 0.00
  найдорожча: —
Середня вартість за містом, грн:
  —
"""


def test_full_report_text() -> None:
    """Повний текст звіту для контрольного набору."""
    records = load_records(DATA_DIR / "parcels.csv")
    assert format_report(make_summary(records), "parcels.csv") == EXPECTED


def test_report_does_not_depend_on_input_order() -> None:
    """Звіт детермінований: перестановка рядків змінює лише список «У дорозі»."""
    records = load_records(DATA_DIR / "parcels.csv")
    reversed_text = format_report(make_summary(list(reversed(records))), "parcels.csv")
    keep = [line for line in EXPECTED.splitlines() if not line.startswith("  UA-")]
    # Найдорожча доставка не залежить від порядку, рядки «У дорозі» — залежать (порядок файла).
    assert [line for line in reversed_text.splitlines() if not line.startswith("  UA-")] == keep


def test_empty_report_text() -> None:
    """Порожній вхід дає звіт із прочерками, а не помилку."""
    assert format_report(make_summary([]), "empty.csv") == EXPECTED_EMPTY


def test_write_report_utf8_lf(tmp_path: Path) -> None:
    """Звіт записується в UTF-8 з \\n, батьківський каталог створюється."""
    output = tmp_path / "nested" / "dir" / "report.txt"
    write_report(output, "Готово\nДругий рядок\n")
    assert output.read_bytes() == "Готово\nДругий рядок\n".encode()


def test_write_report_overwrites(tmp_path: Path) -> None:
    """Повторний запис замінює вміст повністю."""
    output = tmp_path / "report.txt"
    write_report(output, "довгий старий текст\n")
    write_report(output, "новий\n")
    assert output.read_text(encoding="utf-8") == "новий\n"


def test_write_report_to_directory_fails(tmp_path: Path) -> None:
    """Запис у каталог кидає OSError, а не створює порожній звіт."""
    with pytest.raises(OSError):
        write_report(tmp_path, "текст\n")
