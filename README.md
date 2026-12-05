# Каталог книжок (КЗП, лабораторна №4, варіант 1, рівень 1)

Формат CSV (кількість полів визначає зміст):

| Полів | Формат | Зміст |
|---|---|---|
| 4 | `title;author;pages;price` | друкована книжка (лабораторні №2–3) |
| 5 | `...;format` | `printed` або `electronic` (лабораторна №3) |
| 6 | `...;year;genre` | рік і жанр (лабораторна №4) |
| 7 | `...;year;genre;format` | усі поля |

## Структура

```
src/main/java/   Book (абстрактний), PrintedBook, ElectronicBook, BookFormat, BookFactory,
                 PagePrice (record), CatalogReport, CatalogMetrics, BookQueries, Main
checks/          Lab03Check.java, Lab04Check.java — ручні самоперевірки (без JUnit)
data/            input.csv, edge-cases.csv, input-lab03.csv, input-lab04.csv
baseline/        еталони звітів лабораторних №2 і №3 для порівняння через diff
```

## Збирання та запуск

```bash
mkdir -p out/classes out/checks
javac -encoding UTF-8 -d out/classes src/main/java/*.java
javac -encoding UTF-8 -cp out/classes -d out/checks checks/Lab03Check.java checks/Lab04Check.java
java -cp out/classes:out/checks Lab03Check
java -cp out/classes:out/checks Lab04Check      # запускати з кореня проєкту

java -cp out/classes Main --output out/report.txt
diff baseline/lab02-report.txt out/report.txt && echo "Звіт збігається"
java -cp out/classes Main --input data/edge-cases.csv --output out/edge-report.txt
diff baseline/lab02-edge-report.txt out/edge-report.txt && echo "Крайові випадки збігаються"
java -cp out/classes Main --input data/input-lab03.csv --reading-costs --output out/lab03-report.txt
diff baseline/lab03-reading-costs-report.txt out/lab03-report.txt && echo "Вартість читання збігається"

java -cp out/classes Main --input data/input-lab04.csv --queries --find "Кобзар"
```

Параметри: `--input`, `--output`, `--reading-costs`, `--queries`, `--find назва`, `--version`, `--help`.
