"""CSV-звіт про доставлення посилок (лабораторна робота № 6, варіант 15).

Публічний API мінімальний: завантаження записів, підсумок і формування звіту.
Код запуску міститься лише в :mod:`kzp_lab06.cli`.
"""

from .analysis import make_summary, summarize
from .errors import DataError
from .loader import load_records
from .reporting import format_report, write_report

__version__ = "1.0.0"

__all__ = [
    "DataError",
    "__version__",
    "format_report",
    "load_records",
    "make_summary",
    "summarize",
    "write_report",
]
