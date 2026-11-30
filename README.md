# Каталог книжок (КЗП, лабораторна №2, варіант 1, рівень 1)

Формат CSV: `title;author;pages;price` (кома в ціні допускається).

Збирання й запуск:

```bash
javac -encoding UTF-8 -d out/classes src/main/java/*.java
java -cp out/classes Main                       # data/input.csv -> report.txt
java -cp out/classes Main --input data/edge-cases.csv --output out/edge-report.txt
```

Класи: `Book` (незмінна сутність, `fromCsv`), `PagePrice` (record), `CatalogReport` (розбір файлу й звіт, `record LoadResult`), `Main` (аргументи й файли).

`baseline/lab01-input.csv` і `baseline/lab01-report.txt` — вхід і вивід лабораторної №1 для порівняння командою `diff`.
