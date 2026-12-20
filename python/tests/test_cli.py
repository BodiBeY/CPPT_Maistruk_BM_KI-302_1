"""Тести CLI: успішний і помилкові сценарії, коди завершення."""

import os
import subprocess
import sys
from pathlib import Path

from conftest import DATA_DIR, HEADER
from test_reporting import EXPECTED

from kzp_lab07.cli import EXIT_DATA_ERROR, EXIT_OK, EXIT_USAGE, EXIT_WRITE_ERROR, main


def test_success_writes_report(tmp_path: Path, capsys) -> None:
    """Успіх: код 0, звіт записано, вхідний файл не змінено."""
    source = DATA_DIR / "parcels.csv"
    before = source.read_bytes()
    output = tmp_path / "reports" / "summary.txt"

    assert main([str(source), str(output)]) == EXIT_OK
    assert output.read_text(encoding="utf-8") == EXPECTED
    assert source.read_bytes() == before
    assert "Звіт збережено" in capsys.readouterr().out


def test_broken_csv_returns_data_error(tmp_path: Path, capsys) -> None:
    """Пошкоджений CSV: код 1, повідомлення й причина в stderr, звіт не створено."""
    output = tmp_path / "summary.txt"
    assert main([str(DATA_DIR / "parcels-broken.csv"), str(output)]) == EXIT_DATA_ERROR
    error = capsys.readouterr().err
    assert "Помилка даних: Рядок 3: поле weight має бути числом, отримано 'два'" in error
    assert "причина: ValueError" in error
    assert not output.exists()


def test_missing_input_returns_data_error(tmp_path: Path, capsys) -> None:
    """Відсутній вхідний файл: код 1, причина FileNotFoundError."""
    assert main([str(tmp_path / "none.csv"), str(tmp_path / "out.txt")]) == EXIT_DATA_ERROR
    assert "FileNotFoundError" in capsys.readouterr().err


def test_empty_csv_is_success(tmp_path: Path) -> None:
    """CSV лише із заголовком — успішний порожній звіт."""
    source = tmp_path / "empty.csv"
    source.write_text(HEADER, encoding="utf-8")
    output = tmp_path / "summary.txt"
    assert main([str(source), str(output)]) == EXIT_OK
    assert "Записів: 0" in output.read_text(encoding="utf-8")


def test_usage_errors(tmp_path: Path, capsys) -> None:
    """Без аргументів і з однаковими файлами — код 2."""
    assert main([]) == EXIT_USAGE
    source = DATA_DIR / "parcels.csv"
    assert main([str(source), str(source)]) == EXIT_USAGE
    assert "мають бути різними" in capsys.readouterr().err


def test_write_error(tmp_path: Path, capsys) -> None:
    """Вихідний шлях — каталог: код 3."""
    assert main([str(DATA_DIR / "parcels.csv"), str(tmp_path)]) == EXIT_WRITE_ERROR
    assert "Помилка запису звіту" in capsys.readouterr().err


def test_module_entry_point(tmp_path: Path) -> None:
    """python -m kzp_lab07.cli працює як окремий процес і не виконує код під час імпорту."""
    output = tmp_path / "summary.txt"
    src = Path(__file__).resolve().parent.parent / "src"
    completed = subprocess.run(
        [sys.executable, "-m", "kzp_lab07.cli", str(DATA_DIR / "parcels.csv"), str(output)],
        capture_output=True,
        env={**os.environ, "PYTHONPATH": str(src)},
        check=False,
    )
    assert completed.returncode == EXIT_OK
    assert output.read_text(encoding="utf-8") == EXPECTED


def test_import_has_no_side_effects(capsys) -> None:
    """Імпорт пакета нічого не друкує й не запускає CLI."""
    import importlib

    import kzp_lab07.cli

    importlib.reload(kzp_lab07.cli)
    captured = capsys.readouterr()
    assert captured.out == ""
    assert captured.err == ""
