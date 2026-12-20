"""Командний рядок: межа, де помилки стають повідомленнями й кодами завершення.

Коди завершення:
    0 — звіт записано;
    1 — помилка вхідних даних (:class:`DataError`);
    2 — неправильні аргументи (argparse);
    3 — звіт неможливо записати (``OSError``).
"""

import argparse
import sys
from pathlib import Path

from . import __version__
from .analysis import make_summary
from .errors import DataError
from .loader import load_records
from .reporting import format_report, write_report

EXIT_OK = 0
EXIT_DATA_ERROR = 1
EXIT_USAGE = 2
EXIT_WRITE_ERROR = 3


def _use_utf8() -> None:
    """Перемикає stdout і stderr на UTF-8: консоль Windows може мати інше кодування."""
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8")
        except (AttributeError, ValueError):
            # Потік без reconfigure (наприклад, підмінений у тесті) лишаємо як є.
            pass


def build_parser() -> argparse.ArgumentParser:
    """Створює парсер аргументів CLI."""
    parser = argparse.ArgumentParser(
        prog="kzp-lab07",
        description="Звіт про доставлення посилок з CSV (варіант 15).",
    )
    parser.add_argument("input_csv", type=Path, help="вхідний CSV у UTF-8")
    parser.add_argument("output_report", type=Path, help="шлях до текстового звіту")
    parser.add_argument("--version", action="version", version=f"%(prog)s {__version__}")
    return parser


def main(argv: list[str] | None = None) -> int:
    """Читає CSV, будує й записує звіт; повертає код завершення."""
    _use_utf8()
    try:
        args = build_parser().parse_args(argv)
    except SystemExit as exit_request:
        # argparse завершує роботу сам; повертаємо його код (0 для --help, 2 для помилки).
        return int(exit_request.code or 0)

    if args.input_csv.resolve() == args.output_report.resolve():
        print("Помилка: вхідний і вихідний файли мають бути різними", file=sys.stderr)
        return EXIT_USAGE
    try:
        records = load_records(args.input_csv)
    except DataError as error:
        cause = f" (причина: {error.__cause__!r})" if error.__cause__ else ""
        print(f"Помилка даних: {error}{cause}", file=sys.stderr)
        return EXIT_DATA_ERROR

    text = format_report(make_summary(records), args.input_csv.name)
    try:
        write_report(args.output_report, text)
    except OSError as error:
        print(f"Помилка запису звіту: {args.output_report} ({error!r})", file=sys.stderr)
        return EXIT_WRITE_ERROR
    print(f"Звіт збережено: {args.output_report} (записів: {len(records)})")
    return EXIT_OK


if __name__ == "__main__":
    raise SystemExit(main())
