"""Тести читання CSV і створення об'єктів (лаба № 7: записи — об'єкти, а не словники)."""

from pathlib import Path

import pytest
from conftest import DATA_DIR, HEADER

from kzp_lab07.errors import DataError
from kzp_lab07.loader import load_records
from kzp_lab07.models import ExpressParcel, RegularParcel


def test_control_set_is_typed_and_ordered() -> None:
    """Контрольний набір: 7 записів, типи перетворено, порядок файла збережено."""
    records = load_records(DATA_DIR / "parcels.csv")

    assert len(records) == 7
    assert [record.tracking for record in records][:3] == ["UA-3001", "UA-3002", "UA-3003"]
    first = records[0]
    assert first == ExpressParcel("UA-3001", 2.5, "Львів", "in_transit", 2)
    assert isinstance(first.weight, float)
    assert isinstance(first.days, int)


def test_subtype_is_chosen_by_days() -> None:
    """До 2 днів включно — ExpressParcel, далі — RegularParcel; обидва підтипи є в наборі."""
    records = load_records(DATA_DIR / "parcels.csv")
    kinds = {record.tracking: type(record) for record in records}
    assert kinds["UA-3001"] is ExpressParcel  # 2 дні — межа
    assert kinds["UA-3004"] is ExpressParcel  # 0 днів
    assert kinds["UA-3007"] is RegularParcel  # 3 дні
    assert sum(1 for record in records if type(record) is ExpressParcel) == 3


def test_quoted_comma_is_part_of_city() -> None:
    """Кома в лапках не розбиває поле: split(",") тут дав би 6 значень."""
    records = load_records(DATA_DIR / "parcels.csv")
    assert records[1].city == "Київ, Оболонь"


def test_values_are_normalized(write_csv) -> None:
    """Пробіли обрізаються, tracking — верхній регістр, status — нижній."""
    path = write_csv(HEADER + " ua-1 , 1.5 ,  Нова   Каховка ,IN_TRANSIT, 3 \n")
    (record,) = load_records(path)
    assert record == RegularParcel("UA-1", 1.5, "Нова Каховка", "in_transit", 3)


def test_header_only_gives_empty_list(write_csv) -> None:
    """Файл лише із заголовком — коректний порожній набір."""
    assert load_records(write_csv(HEADER)) == []


def test_zero_byte_file_is_rejected(write_csv) -> None:
    """Порожній файл без заголовка відхиляється."""
    with pytest.raises(DataError, match="немає рядка заголовка"):
        load_records(write_csv(""))


def test_boundary_values_are_accepted(write_csv) -> None:
    """Граничні значення: days = 0 і найменша додатна вага."""
    (record,) = load_records(write_csv(HEADER + "UA-1,0.01,Київ,created,0\n"))
    assert record.days == 0
    assert record.weight == 0.01


def test_bad_number_keeps_cause(write_csv) -> None:
    """Хибне число: номер рядка, назва поля й першопричина ValueError (як у лабі № 6)."""
    path = write_csv(HEADER + "UA-1,1.0,Київ,created,1\nUA-2,два,Львів,created,1\n")
    with pytest.raises(DataError) as info:
        load_records(path)
    assert str(info.value) == "Рядок 3: поле weight має бути числом, отримано 'два'"
    assert isinstance(info.value.__cause__, ValueError)


def test_bad_int_keeps_cause(write_csv) -> None:
    """Дробове значення в days не є цілим числом."""
    with pytest.raises(DataError, match="поле days має бути цілим числом") as info:
        load_records(write_csv(HEADER + "UA-1,1.0,Київ,created,1.5\n"))
    assert isinstance(info.value.__cause__, ValueError)


@pytest.mark.parametrize(
    ("line", "message"),
    [
        ("UA-1,0,Київ,created,1", "поле weight має бути більшим за 0"),
        ("UA-1,-2.5,Київ,created,1", "поле weight має бути більшим за 0"),
        ("UA-1,nan,Київ,created,1", "поле weight має бути більшим за 0"),
        ("UA-1,1.0,Київ,created,-1", "поле days не може бути від'ємним"),
        ("UA-1,1.0,Київ,lost,1", "поле status має бути одним із"),
    ],
)
def test_invalid_values(write_csv, line: str, message: str) -> None:
    """Нуль, від'ємні числа, NaN і невідомий статус відхиляє setter моделі; loader додає рядок."""
    with pytest.raises(DataError, match="Рядок 2: " + message) as info:
        load_records(write_csv(HEADER + line + "\n"))
    assert isinstance(info.value.__cause__, ValueError)


def test_missing_column(write_csv) -> None:
    """Відсутній стовпець виявляється за заголовком."""
    with pytest.raises(DataError, match="відсутні стовпці days"):
        load_records(write_csv("tracking,weight,city,status\nUA-1,1.0,Київ,created\n"))


def test_unknown_column(write_csv) -> None:
    """Зайвий стовпець у заголовку відхиляється."""
    with pytest.raises(DataError, match="невідомі стовпці size"):
        load_records(write_csv("tracking,weight,city,status,days,size\n"))


def test_missing_value_in_row(write_csv) -> None:
    """Рядок без останнього значення: DictReader дає None."""
    with pytest.raises(DataError, match="Рядок 2: відсутнє значення поля days"):
        load_records(write_csv(HEADER + "UA-1,1.0,Київ,created\n"))


def test_empty_value_in_row(write_csv) -> None:
    """Порожнє текстове значення відхиляється."""
    with pytest.raises(DataError, match="Рядок 2: відсутнє значення поля city"):
        load_records(write_csv(HEADER + "UA-1,1.0, ,created,1\n"))


def test_extra_values_in_row(write_csv) -> None:
    """Зайві значення в рядку відхиляються."""
    with pytest.raises(DataError, match="Рядок 2: зайві значення"):
        load_records(write_csv(HEADER + "UA-1,1.0,Київ,created,1,x\n"))


def test_duplicate_tracking(write_csv) -> None:
    """Дубль номера посилки: вказано обидва рядки."""
    path = write_csv(HEADER + "UA-1,1.0,Київ,created,1\nua-1,2.0,Львів,created,2\n")
    with pytest.raises(DataError, match="Рядок 3: tracking 'UA-1' уже є в рядку 2"):
        load_records(path)


def test_crlf_and_lf_give_same_records(write_csv) -> None:
    """Роздільники рядків Windows і Unix дають однаковий результат."""
    text = HEADER + "UA-1,1.0,Київ,created,1\n"
    assert load_records(write_csv(text, "lf.csv")) == load_records(
        write_csv(text.replace("\n", "\r\n"), "crlf.csv")
    )


def test_missing_file_keeps_os_error(tmp_path: Path) -> None:
    """Відсутній файл: DataError з першопричиною FileNotFoundError."""
    with pytest.raises(DataError, match="Не вдалося прочитати файл") as info:
        load_records(tmp_path / "missing.csv")
    assert isinstance(info.value.__cause__, FileNotFoundError)


def test_non_utf8_file_is_rejected(tmp_path: Path) -> None:
    """Файл у cp1251 не читається як UTF-8."""
    path = tmp_path / "cp1251.csv"
    path.write_bytes((HEADER + "UA-1,1.0,Київ,created,1\n").encode("cp1251"))
    with pytest.raises(DataError, match="не в кодуванні UTF-8") as info:
        load_records(path)
    assert isinstance(info.value.__cause__, UnicodeDecodeError)
