# Каталог книжок (КЗП, лабораторна №3, варіант 1, рівень 1)

Формат CSV: `title;author;pages;price[;format]`. Чотири поля — друкована книжка (як у лабораторній №2);
необов'язкове п'яте поле `printed` або `electronic` задає формат.

## Структура

```
src/main/java/   Book (абстрактний), PrintedBook, ElectronicBook, BookFormat (enum),
                 BookFactory, PagePrice (record), CatalogReport, Main
checks/          Lab03Check.java — ручна самоперевірка (без JUnit)
data/            input.csv, edge-cases.csv, input-lab03.csv
baseline/        еталони лабораторної №2 для порівняння через diff
```

## Збирання та запуск

```bash
mkdir -p out/classes out/checks
javac -encoding UTF-8 -d out/classes src/main/java/*.java
javac -encoding UTF-8 -cp out/classes -d out/checks checks/Lab03Check.java
java -cp out/classes:out/checks Lab03Check

java -cp out/classes Main --output out/report.txt
diff baseline/lab02-report.txt out/report.txt && echo "Звіт збігається"
java -cp out/classes Main --input data/edge-cases.csv --output out/edge-report.txt
diff baseline/lab02-edge-report.txt out/edge-report.txt && echo "Крайові випадки збігаються"

java -cp out/classes Main --input data/input-lab03.csv --reading-costs
```

Параметри: `--input`, `--output`, `--reading-costs`, `--version`, `--help`.
