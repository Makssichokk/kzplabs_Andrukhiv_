package ua.lpnu.kzp.catalog.app;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import ua.lpnu.kzp.catalog.bookio.BookCsvImporter;
import ua.lpnu.kzp.catalog.bookio.BookRecord;
import ua.lpnu.kzp.catalog.bookio.CatalogLoader;
import ua.lpnu.kzp.catalog.csv.CsvExportException;
import ua.lpnu.kzp.catalog.csv.CsvExporter;
import ua.lpnu.kzp.catalog.model.Book;
import ua.lpnu.kzp.catalog.storage.Repository;

/**
 * Точка входу. Експорт працює з даними основного каталогу: CatalogLoader читає
 * книги, BookRecord.from перетворює їх, Repository зберігає, CsvExporter записує.
 * Коди завершення: 0 успіх, 1 помилка даних або round-trip, 2 помилка аргументів.
 */
public final class Main {
    static final String USAGE = String.join("\n",
            "Використання: java -cp out/classes ua.lpnu.kzp.catalog.app.Main [параметри]",
            "  --catalog <файл>   основний каталог (типово data/catalog.csv)",
            "  --queries          аналітика (Stream API)",
            "  --find <текст>     пошук за назвою або автором",
            "  --export <файл>    експорт каталогу в UTF-8 CSV і перевірка round-trip",
            "  --import <файл>    імпорт CSV, створеного --export",
            "Без параметрів друкується звіт за каталогом.");

    private Main() {
    }

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        System.exit(run(args, out, err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        Path catalog = Path.of("data", "catalog.csv");
        boolean queries = false;
        String find = null;
        String export = null;
        String importFile = null;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            boolean hasValue = i + 1 < args.length;
            switch (arg) {
                case "--queries" -> queries = true;
                case "--catalog" -> {
                    if (!hasValue) {
                        return usage(err, "після --catalog потрібен файл");
                    }
                    catalog = Path.of(args[++i]);
                }
                case "--find" -> {
                    if (!hasValue) {
                        return usage(err, "після --find потрібен текст");
                    }
                    find = args[++i];
                }
                case "--export" -> {
                    if (!hasValue) {
                        return usage(err, "після --export потрібен файл");
                    }
                    export = args[++i];
                }
                case "--import" -> {
                    if (!hasValue) {
                        return usage(err, "після --import потрібен файл");
                    }
                    importFile = args[++i];
                }
                default -> {
                    return usage(err, "невідомий параметр " + arg);
                }
            }
        }
        try {
            if (importFile != null) {
                return runImport(Path.of(importFile), out);
            }
            Repository<Book> books = new Repository<>();
            for (Book book : CatalogLoader.load(catalog)) {
                books.add(book);
            }
            if (export != null) {
                return runExport(books, Path.of(export), out);
            }
            if (find != null) {
                String text = find;
                List<Book> found = books.find(b -> Queries.matches(b, text));
                out.println("Знайдено: " + found.size());
                found.forEach(b -> out.println("  " + Queries.line(b)));
            } else if (queries) {
                Queries.analytics(books.all()).forEach(out::println);
            } else {
                Queries.report(books.all()).forEach(out::println);
            }
            return 0;
        } catch (CsvExportException e) {
            err.println("Помилка: " + e.getMessage());
            for (Throwable c = e.getCause(); c != null; c = c.getCause()) {
                err.println("Причина: " + c);
            }
            return 1;
        }
    }

    private static int runExport(Repository<Book> books, Path target, PrintStream out)
            throws CsvExportException {
        Repository<BookRecord> records = new Repository<>();
        for (Book book : books.all()) {
            records.add(BookRecord.from(book));
        }
        new CsvExporter<>(BookRecord.class).write(target, records.all());
        List<BookRecord> restored = BookCsvImporter.read(target);
        out.println("Експортовано записів: " + records.size());
        boolean equal = restored.equals(records.all());
        out.println(equal ? "Round-trip: списки рівні" : "Round-trip: списки різні");
        return equal ? 0 : 1;
    }

    private static int runImport(Path source, PrintStream out) throws CsvExportException {
        Repository<BookRecord> records = new Repository<>();
        for (BookRecord record : BookCsvImporter.read(source)) {
            records.add(record);
        }
        out.println("Імпортовано записів: " + records.size());
        int n = 1;
        for (BookRecord record : records.all()) {
            out.println("  " + n++ + ". " + record);
        }
        return 0;
    }

    private static int usage(PrintStream err, String problem) {
        err.println("Помилка: " + problem);
        err.println(USAGE);
        return 2;
    }
}
