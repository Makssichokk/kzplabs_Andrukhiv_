"""Пакет kzp_lab06: звіт за CSV-каталогом книжок."""

from .analysis import make_summary, stream_summary, summarize
from .errors import DataError
from .loader import iter_records, load_records
from .reporting import format_report, write_report

__all__ = [
    "DataError",
    "format_report",
    "iter_records",
    "load_records",
    "make_summary",
    "stream_summary",
    "summarize",
    "write_report",
]
