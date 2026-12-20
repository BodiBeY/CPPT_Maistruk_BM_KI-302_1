"""Спільні фікстури тестів."""

from collections.abc import Callable
from pathlib import Path

import pytest

HEADER = "tracking,weight,city,status,days\n"

#: Контрольний набір data/parcels.csv.
DATA_DIR = Path(__file__).resolve().parent.parent / "data"


@pytest.fixture
def write_csv(tmp_path: Path) -> Callable[[str], Path]:
    """Повертає функцію, що записує CSV-текст у тимчасовий файл UTF-8."""

    def write(text: str, name: str = "input.csv") -> Path:
        path = tmp_path / name
        path.write_text(text, encoding="utf-8", newline="")
        return path

    return write
