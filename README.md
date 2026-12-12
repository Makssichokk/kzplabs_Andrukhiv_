# kzp-lab06: звіт за CSV-каталогом книжок (КЗП, лабораторна №6, варіант 1)

Python-пакет читає CSV із книгами, перетворює поля на типізовані значення, відбирає книги
з `year >= 2020`, рахує книги за жанрами, збирає множину авторів і записує текстовий звіт
(кількість, сумарні сторінки, найдовша книга).

## Формат CSV

Заголовок: `title,author,year,pages,genre`. `year` і `pages` — цілі числа не менше 0, решта — непорожній
текст (зайві пробіли прибираються). Значення з комою чи лапками екранує модуль `csv`:
`"Місто, яке читає",Олена Коваль,2022,320,Роман`.
Файл лише із заголовком дає звіт із нулями; файл без заголовка дає `DataError`.

## Структура

```
pyproject.toml          пакет, залежності розробки, команда kzp-lab06, налаштування pytest і ruff
src/kzp_lab06/          errors.py, loader.py, analysis.py, reporting.py, cli.py, __init__.py
tests/                  test_loader.py, test_analysis.py, test_reporting.py, test_cli.py
data/input.csv          контрольний файл (8 записів)
baseline/summary.txt    еталонний звіт для data/input.csv
scripts/                verify_wheel.py (wheel у чистому середовищі), measure_memory.py (зірочка)
.github/workflows/      ci.yml (Ubuntu, Windows, macOS)
report/                 звіт з лабораторної роботи (DOCX і PDF)
```

## Команди

```bash
python -m venv .venv
source .venv/bin/activate            # Windows: .venv\Scripts\activate
python -m pip install -e ".[dev]"

python -m pytest
ruff check .
ruff format --check .

python -m build
python scripts/verify_wheel.py
python scripts/measure_memory.py

python -m kzp_lab06.cli data/input.csv reports/summary.txt
kzp-lab06 data/input.csv reports/summary.txt --minimum-year 2021 --stream
```

Коди завершення CLI: 0 — успіх, 1 — помилка даних, 2 — помилка аргументів, 3 — помилка файла,
4 — неочікувана помилка.
