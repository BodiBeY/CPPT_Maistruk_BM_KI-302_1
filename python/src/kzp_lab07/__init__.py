"""Об'єктний CSV-звіт про доставлення посилок (лабораторна робота № 7, варіант 15).

Публічний API: модель (:class:`Parcel` і підтипи), завантаження, підсумок і звіт.
Код запуску міститься лише в :mod:`kzp_lab07.cli`.
"""

from .analysis import make_summary, summarize
from .errors import DataError
from .loader import load_records
from .models import (
    CostedParcel,
    ExpressParcel,
    Parcel,
    RegularParcel,
    ReportSummary,
    WeightTotals,
    make_parcel,
)
from .reporting import format_report, write_report

__version__ = "2.0.0"

__all__ = [
    "CostedParcel",
    "DataError",
    "ExpressParcel",
    "Parcel",
    "RegularParcel",
    "ReportSummary",
    "WeightTotals",
    "__version__",
    "format_report",
    "load_records",
    "make_parcel",
    "make_summary",
    "summarize",
    "write_report",
]
