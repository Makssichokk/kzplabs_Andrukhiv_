import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Консольний застосунок «Каталог книжок»: лише аргументи, файли й вивід. Логіки предметної області тут немає. */
public final class Main {

    static final String VERSION = "3.0.0";
    private static final String DEFAULT_INPUT = "data/input.csv";
    private static final String DEFAULT_OUTPUT = "report.txt";

    private Main() {
    }

    /**
     * Точка входу.
     *
     * @param args аргументи: --help, --version, --input файл, --output файл, --reading-costs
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
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    out.println("Використання: java -cp out/classes Main [--input файл] [--output файл] [--reading-costs] [--version] [--help]");
                    return 0;
                }
                case "--reading-costs" -> readingCosts = true;
                case "--version" -> {
                    out.println("Каталог книжок, версія " + VERSION);
                    return 0;
                }
                case "--input", "--output" -> {
                    if (i + 1 >= args.length) {
                        err.println("Для " + args[i] + " потрібне значення.");
                        return 2;
                    }
                    if (args[i].equals("--input")) {
                        input = args[++i];
                    } else {
                        output = args[++i];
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
            out.print(report);
            Path outPath = Path.of(output);
            Path parent = outPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outPath, report, StandardCharsets.UTF_8);
            return 0;
        } catch (IOException e) {
            err.println("Помилка роботи з файлом: " + e.getMessage());
            return 1;
        }
    }
}
