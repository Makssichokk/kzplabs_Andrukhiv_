"""Сумісність із лабораторною №6: об'єктна модель дає ті самі результати, що й словники."""

from pathlib import Path

import pytest
from legacy_reference import legacy_report, read_dicts

from kzp_lab07.analysis import make_summary
from kzp_lab07.loader import load_books
from kzp_lab07.reporting import format_report

ROOT = Path(__file__).resolve().parents[1]
FILES = ("input.csv", "input_audio.csv")


@pytest.mark.parametrize("name", FILES)
@pytest.mark.parametrize("year", [0, 2018, 2019, 2020, 2021, 2022, 2023, 3000])
def test_object_report_equals_dict_report(name: str, year: int) -> None:
    """Базовий звіт об'єктної моделі збігається зі словниковою на всіх порогах."""
    path = ROOT / "data" / name
    objects = format_report(make_summary(load_books(path), year))
    assert objects == legacy_report(read_dicts(path), year)


def test_report_equals_lab6_baseline_byte_for_byte() -> None:
    """Звіт для data/input.csv збігається з еталоном лабораторної №6 байт у байт."""
    text = format_report(make_summary(load_books(ROOT / "data" / "input.csv")))
    assert text.encode("utf-8") == (ROOT / "baseline" / "summary.txt").read_bytes()


def test_reading_section_is_pure_addition() -> None:
    """--reading лише дописує розділ: початок звіту не змінюється."""
    summary = make_summary(load_books(ROOT / "data" / "input_audio.csv"))
    assert format_report(summary, reading=True).startswith(format_report(summary))
