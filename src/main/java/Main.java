import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Консольний застосунок «Каталог книжок»: лише аргументи, файли й вивід. Логіки предметної області тут немає. */
public final class Main {

    static final String VERSION = "5.0.0";
    private static final String DEFAULT_INPUT = "data/input.csv";
    private static final String DEFAULT_OUTPUT = "report.txt";

    private Main() {
    }

    /**
     * Точка входу.
     *
     * @param args аргументи: --help, --version, --input файл, --output файл, --reading-costs, --queries, --find назва, --export файл, --import файл
     */
    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        int code = run(args, out, err);
        if (code != 0) {
            System.exit(code);
        }
    }

    /**
     * Виконує програму й повертає код завершення (0 — успіх, 1 — помилка файлу, 2 — хибні аргументи).
     *
     * @param args аргументи командного рядка
     * @param out  потік звичайного виводу
     * @param err  потік повідомлень про помилки
     * @return код завершення
     */
    static int run(String[] args, PrintStream out, PrintStream err) {
        String input = DEFAULT_INPUT;
        String output = DEFAULT_OUTPUT;
        boolean readingCosts = false;
        boolean queries = false;
        String find = null;
        String exportPath = null;
        String importPath = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    out.println("Використання: java -cp out/classes Main [--input файл] [--output файл] [--reading-costs] [--queries] [--find назва] [--export файл] [--import файл] [--version] [--help]");
                    return 0;
                }
                case "--reading-costs" -> readingCosts = true;
                case "--queries" -> queries = true;
                case "--version" -> {
                    out.println("Каталог книжок, версія " + VERSION);
                    return 0;
                }
                case "--input", "--output", "--find", "--export", "--import" -> {
                    if (i + 1 >= args.length) {
                        err.println("Для " + args[i] + " потрібне значення.");
                        return 2;
                    }
                    switch (args[i]) {
                        case "--input" -> input = args[++i];
                        case "--output" -> output = args[++i];
                        case "--find" -> find = args[++i];
                        case "--export" -> exportPath = args[++i];
                        default -> importPath = args[++i];
                    }
                }
                default -> {
                    err.println("Невідомий параметр: " + args[i]);
                    return 2;
                }
            }
        }
        Path inPath = Path.of(input);
        if (!Files.isRegularFile(inPath)) {
            err.println("Вхідний файл не знайдено: " + input);
            return 1;
        }
        try {
            List<String> lines = Files.readAllLines(inPath, StandardCharsets.UTF_8);
            CatalogReport.LoadResult result = CatalogReport.load(lines);
            String report = CatalogReport.build(result);
            if (readingCosts) {
                report += CatalogReport.buildReadingCosts(result.books());
            }
            if (queries) {
                report += CatalogReport.buildQueries(result.books(), find);
            }
            out.print(report);
            Path outPath = Path.of(output);
            Path parent = outPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outPath, report, StandardCharsets.UTF_8);
            return csvStep(exportPath, importPath, result.books(), out, err);
        } catch (IOException e) {
            err.println("Помилка роботи з файлом: " + e.getMessage());
            return 1;
        }
    }

    /**
     * Виконує CSV-експорт (з перевіркою round-trip) та імпорт, якщо їх запитано.
     * Помилки CSV виводить разом із причиною.
     */
    private static int csvStep(String exportPath, String importPath, List<Book> books,
                               PrintStream out, PrintStream err) {
        try {
            if (exportPath != null) {
                Repository<BookRecord> repository = new Repository<>();
                int skipped = 0;
                for (Book book : books) {
                    try {
                        repository.add(BookRecord.from(book));
                    } catch (IllegalArgumentException e) {
                        skipped++;
                    }
                }
                Path path = Path.of(exportPath);
                Path parent = path.toAbsolutePath().getParent();
                if (parent != null) {
                    try {
                        Files.createDirectories(parent);
                    } catch (IOException e) {
                        throw new CsvExportException("Не вдалося створити каталог " + parent, e);
                    }
                }
                new CsvExporter<>(BookRecord.class).write(path, repository.all());
                out.println("Експортовано записів: " + repository.size());
                if (skipped > 0) {
                    out.println("Пропущено без року, жанру або з роком поза межами 1450-2100: " + skipped);
                }
                List<BookRecord> restored = BookCsvImporter.read(path);
                out.println(repository.all().equals(restored)
                        ? "Round-trip: списки рівні" : "Round-trip: списки відрізняються");
            }
            if (importPath != null) {
                List<BookRecord> imported = BookCsvImporter.read(Path.of(importPath));
                out.println("Імпортовано записів: " + imported.size());
                imported.forEach(r -> out.println("  " + r));
            }
            return 0;
        } catch (CsvExportException e) {
            err.println("Помилка CSV: " + e.getMessage());
            if (e.getCause() != null) {
                err.println("Причина: " + e.getCause());
            }
            return 1;
        }
    }
}
