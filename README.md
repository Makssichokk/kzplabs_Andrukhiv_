# kzp-lab07: об'єктна обробка даних у Python

Лабораторна робота №7 з дисципліни «Кросплатформні засоби програмування»,
варіант 1, предметна область «Бібліотека». Продовження лабораторної №6:
словникові записи замінено об'єктами `PrintedBook` і `AudioBook`, формат
CSV і базовий звіт не змінилися.

## Структура

```text
kzp-lab07/
├── pyproject.toml          пакет, залежності, налаштування pytest і ruff
├── src/kzp_lab07/          errors, models, loader, analysis, reporting, cli
├── tests/                  тести pytest і еталонні обчислення legacy_reference.py
├── data/                   input.csv, input_audio.csv
├── baseline/               еталонні звіти summary.txt і reading_audio.txt
├── scripts/                verify_wheel.py, measure_memory.py
├── .github/workflows/      ci.yml (Ubuntu, Windows, macOS)
└── report/                 звіт (DOCX і PDF)
```

## Запуск

```bash
python -m venv .venv && source .venv/bin/activate   # Windows: .venv\Scripts\activate
python -m pip install -e ".[dev]"
python -m pytest
ruff check .
ruff format --check .
python -m build
python scripts/verify_wheel.py
python scripts/measure_memory.py
kzp-lab07 data/input.csv reports/summary.txt
kzp-lab07 data/input_audio.csv reports/reading.txt --reading
```

Підтип книги визначає суфікс `(audio)` у назві (без урахування регістру):
формат CSV не має окремого поля для виду книги.

Коди завершення: 0 — успіх, 1 — помилка даних, 2 — помилка аргументів,
3 — помилка файла, 4 — неочікувана помилка.
