# Каталог книжок (КЗП, лабораторна №5, варіант 1, рівень 1)

Формат вхідного CSV (кількість полів визначає зміст): 4 поля `title;author;pages;price`,
5 полів `...;format`, 6 полів `...;year;genre`, 7 полів `...;year;genre;format`.
Формат експорту (`--export`) окремий: `автор,жанр,сторінки,назва,рік`, UTF-8, значення з комою,
лапками чи перенесенням рядка беруться в лапки.

## Структура

```
src/main/java/   Book (абстрактний), PrintedBook, ElectronicBook, BookFormat, BookFactory, PagePrice,
                 CatalogReport, CatalogMetrics, BookQueries, Main,
                 Repository<T>, CsvColumn, CsvExportException, BookRecord, CsvExporter<T>,
                 CsvParser, BookCsvImporter
checks/          Lab03Check, Lab04Check, Lab05Check — ручні самоперевірки (без JUnit)
data/            input.csv, edge-cases.csv, input-lab03.csv, input-lab04.csv, input-lab05.csv, bad-export.csv
baseline/        еталони попередніх робіт і lab05-export.csv для порівняння через diff
```

## Збирання та запуск (з кореня проєкту)

```bash
mkdir -p out/classes out/checks
javac -encoding UTF-8 -d out/classes src/main/java/*.java
javac -encoding UTF-8 -cp out/classes -d out/checks checks/*.java
java -cp out/classes:out/checks Lab03Check
java -cp out/classes:out/checks Lab04Check
java -cp out/classes:out/checks Lab05Check

java -cp out/classes Main --input data/input-lab05.csv --export out/export.csv
diff baseline/lab05-export.csv out/export.csv && echo "Експорт збігається"
java -cp out/classes Main --import out/export.csv
java -cp out/classes Main --import data/bad-export.csv       # помилка формату
```

Параметри: `--input`, `--output`, `--reading-costs`, `--queries`, `--find назва`,
`--export файл`, `--import файл`, `--version`, `--help`.
