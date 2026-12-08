package ua.lpnu.kzp.catalog;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import ua.lpnu.kzp.catalog.app.Main;
import ua.lpnu.kzp.catalog.bookio.BookCsvImporter;
import ua.lpnu.kzp.catalog.bookio.BookRecord;
import ua.lpnu.kzp.catalog.bookio.CatalogLoader;
import ua.lpnu.kzp.catalog.csv.CsvColumn;
import ua.lpnu.kzp.catalog.csv.CsvExportException;
import ua.lpnu.kzp.catalog.csv.CsvExporter;
import ua.lpnu.kzp.catalog.csv.CsvParser;
import ua.lpnu.kzp.catalog.model.Book;
import ua.lpnu.kzp.catalog.model.ElectronicBook;
import ua.lpnu.kzp.catalog.model.PrintedBook;
import ua.lpnu.kzp.catalog.storage.Repository;

/** Автономна перевірка без JUnit: запускається з кореня проєкту. */
public final class Lab05Check {
    private static final PrintStream OUT =
            new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private static int total;
    private static int failed;

    interface Action {
        void run() throws Exception;
    }

    enum Mood { GOOD, BAD }

    static final class Plain {
        String a = "x";
    }

    static final class Sample {
        @CsvColumn("дата") private final LocalDate date = LocalDate.of(2024, 5, 1);
        @CsvColumn("настрій") private final Mood mood = Mood.GOOD;
        @CsvColumn("кількість") private final int count = 7;
        private final String hidden = "не експортується";
        @CsvColumn("статичне") static final int STATIC = 1;
    }

    static final class Twice {
        @CsvColumn("x") private final int a = 1;
        @CsvColumn("x") private final int b = 2;
    }

    static void check(String name, boolean ok) {
        total++;
        if (!ok) {
            failed++;
            OUT.println("ПОМИЛКА: " + name);
        }
    }

    static void expect(String name, Action action, Class<? extends Throwable> type,
            Class<? extends Throwable> cause) {
        try {
            action.run();
            check(name + " (виняток не виник)", false);
        } catch (Throwable t) {
            boolean ok = type.isInstance(t)
                    && (cause == null ? t.getCause() == null : cause.isInstance(t.getCause()));
            check(name, ok);
            if (!ok) {
                OUT.println("   отримано: " + t + " / причина: " + t.getCause());
            }
        }
    }

    static Path write(Path dir, String name, String text) throws Exception {
        Path file = dir.resolve(name);
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }

    static int run(String[] args, StringBuilder out, StringBuilder err) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ByteArrayOutputStream e = new ByteArrayOutputStream();
        int code = Main.run(args, new PrintStream(o, true, StandardCharsets.UTF_8),
                new PrintStream(e, true, StandardCharsets.UTF_8));
        out.append(o.toString(StandardCharsets.UTF_8));
        err.append(e.toString(StandardCharsets.UTF_8));
        return code;
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("lab05");
        repository();
        annotationAndHeader();
        escaping(tmp);
        records();
        roundTrip(tmp);
        catalog(tmp);
        integration(tmp);
        negative(tmp);
        OUT.println("Перевірок: " + total + ", помилок: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    static void repository() {
        Repository<String> repo = new Repository<>();
        repo.add("a");
        List<String> snapshot = repo.all();
        repo.add("b");
        check("знімок не змінюється після add", snapshot.size() == 1 && repo.size() == 2);
        expect("знімок незмінний", () -> snapshot.add("x"),
                UnsupportedOperationException.class, null);
        check("find зі збігом", repo.find(s -> s.equals("b")).equals(List.of("b")));
        check("find без збігів", repo.find(s -> s.equals("z")).isEmpty());
        Predicate<Object> any = o -> o.toString().equals("a");
        check("Predicate<? super T> приймає Predicate<Object>", repo.find(any).size() == 1);
        expect("add(null)", () -> repo.add(null), NullPointerException.class, null);
        expect("find повертає незмінний список", () -> repo.find(s -> true).add("x"),
                UnsupportedOperationException.class, null);
    }

    static void annotationAndHeader() throws Exception {
        Retention retention = CsvColumn.class.getAnnotation(Retention.class);
        Target target = CsvColumn.class.getAnnotation(Target.class);
        check("@CsvColumn має RUNTIME", retention.value() == RetentionPolicy.RUNTIME);
        check("@CsvColumn лише для полів",
                target.value().length == 1 && target.value()[0] == ElementType.FIELD);
        CsvExporter<BookRecord> exporter = new CsvExporter<>(BookRecord.class);
        check("порядок стовпців за Java-іменем",
                exporter.header().equals("автор,жанр,сторінки,назва,рік"));
        check("заголовок для порожнього списку",
                exporter.toCsv(List.of()).equals("автор,жанр,сторінки,назва,рік\n"));
        CsvExporter<Sample> other = new CsvExporter<>(Sample.class);
        check("інший клас: заголовок", other.header().equals("кількість,дата,настрій"));
        check("інший клас: LocalDate, enum, int; без поля без анотації й статичного",
                other.toCsv(List.of(new Sample())).equals(
                        "кількість,дата,настрій\n7,2024-05-01,GOOD\n"));
        expect("клас без анотацій", () -> new CsvExporter<>(Plain.class),
                CsvExportException.class, null);
        expect("повторна назва стовпця", () -> new CsvExporter<>(Twice.class),
                CsvExportException.class, null);
    }

    static void escaping(Path tmp) throws Exception {
        check("кома", CsvExporter.escape("a,b").equals("\"a,b\""));
        check("лапки", CsvExporter.escape("a\"b").equals("\"a\"\"b\""));
        check("перенесення рядка", CsvExporter.escape("a\nb").equals("\"a\nb\""));
        check("звичайне значення без змін", CsvExporter.escape("abc").equals("abc"));
        check("порожнє значення", CsvExporter.escape("").isEmpty());
        String line = CsvExporter.escape("Коваль, Марія \"Мері\"") + ",КІ-302";
        check("наївний split(\",\") помиляється", line.split(",").length != 2);
        List<List<String>> parsed = CsvParser.parse(line + "\n", ',');
        check("парсер відновлює значення",
                parsed.size() == 1 && parsed.get(0).equals(
                        List.of("Коваль, Марія \"Мері\"", "КІ-302")));
        check("\\r\\n як межа запису", CsvParser.parse("a,b\r\nc,d\r\n", ',').size() == 2);
        check("перенесення в лапках не завершує запис",
                CsvParser.parse("\"a\nb\",c\n", ',').size() == 1);
        check("порожні рядки пропускаються", CsvParser.parse("a\n\n\nb\n", ',').size() == 2);
        check("порожнє поле зберігається",
                CsvParser.parse("a,,c\n", ',').get(0).equals(List.of("a", "", "c")));
        check("роздільник «;»",
                CsvParser.parse("\"a;b\";c\n", ';').get(0).equals(List.of("a;b", "c")));
        expect("незакриті лапки", () -> CsvParser.parse("\"abc", ','),
                CsvExportException.class, null);
    }

    static void records() {
        BookRecord ok = new BookRecord("Назва", "Автор", 2000, 10, "Жанр");
        check("рівність за всіма полями",
                ok.equals(new BookRecord("Назва", "Автор", 2000, 10, "Жанр"))
                        && ok.hashCode() == new BookRecord("Назва", "Автор", 2000, 10, "Жанр")
                                .hashCode());
        check("відмінність в одному полі",
                !ok.equals(new BookRecord("Назва", "Автор", 2000, 11, "Жанр")));
        Book printed = new PrintedBook("Книга", "Автор", 2020, 100, "Роман", 200.0);
        Book electronic = new ElectronicBook("Книга", "Автор", 2020, 100, "Роман", 200.0);
        check("BookRecord.from(Book) копіює п'ять полів",
                BookRecord.from(printed).equals(
                        new BookRecord("Книга", "Автор", 2020, 100, "Роман")));
        check("записи з друкованої й електронної книги рівні",
                BookRecord.from(printed).equals(BookRecord.from(electronic)));
        check("поліморфна ціна: друкована", printed.finalPrice() == 200.0);
        check("поліморфна ціна: електронна зі знижкою", electronic.finalPrice() == 180.0);
        check("вид книги", printed.kind().equals("друкована")
                && electronic.kind().equals("електронна"));
        check("fromCsv у порядку стовпців експортера",
                BookRecord.fromCsv(List.of("Автор", "Жанр", "10", "Назва", "2000")).equals(ok));
        expect("порожня назва", () -> new BookRecord(" ", "А", 2000, 1, "Ж"),
                IllegalArgumentException.class, null);
        expect("порожній автор", () -> new BookRecord("Н", "", 2000, 1, "Ж"),
                IllegalArgumentException.class, null);
        expect("рік 1449", () -> new BookRecord("Н", "А", 1449, 1, "Ж"),
                IllegalArgumentException.class, null);
        expect("рік 2101", () -> new BookRecord("Н", "А", 2101, 1, "Ж"),
                IllegalArgumentException.class, null);
        expect("0 сторінок", () -> new BookRecord("Н", "А", 2000, 0, "Ж"),
                IllegalArgumentException.class, null);
        expect("порожній жанр", () -> new BookRecord("Н", "А", 2000, 1, null),
                IllegalArgumentException.class, null);
        expect("від'ємна ціна", () -> new PrintedBook("Н", "А", 2000, 1, "Ж", -1),
                IllegalArgumentException.class, null);
    }

    static void roundTrip(Path tmp) throws Exception {
        List<BookRecord> originals = List.of(
                new BookRecord("Місто, яке читає", "Олена Коваль", 2022, 320, "Роман"),
                new BookRecord("Книга \"Мрія\"", "Андрій Петренко", 2019, 256, "Поезія"),
                new BookRecord("Рядок\nз перенесенням", "Автор, Другий", 1450, 1, "Жанр"),
                new BookRecord("Межа року", "Автор", 2100, 9999, "Жанр"),
                new BookRecord("  Пробіли  ", "Автор", 2000, 5, "Жанр"),
                new BookRecord("Ще одна", "Автор", 2001, 12, "Жанр"));
        CsvExporter<BookRecord> exporter = new CsvExporter<>(BookRecord.class);
        Path file = tmp.resolve("sub").resolve("books.csv");
        exporter.write(file, originals);
        String text = Files.readString(file, StandardCharsets.UTF_8);
        check("UTF-8: українські літери збережено", text.contains("Місто, яке читає"));
        check("фізичних рядків: заголовок + 6 записів + 1 перенесення",
                text.lines().count() == 8);
        List<BookRecord> restored = BookCsvImporter.read(file);
        check("відновлено 6 об'єктів", restored.size() == 6);
        check("round-trip: equals списків", originals.equals(restored));
        Path emptyFile = tmp.resolve("empty-set.csv");
        exporter.write(emptyFile, List.of());
        check("порожній набір: лише заголовок",
                Files.readString(emptyFile, StandardCharsets.UTF_8)
                        .equals("автор,жанр,сторінки,назва,рік\n"));
        check("порожній набір: 0 записів", BookCsvImporter.read(emptyFile).isEmpty());
    }

    static void catalog(Path tmp) throws Exception {
        List<Book> books = CatalogLoader.load(Path.of("data", "catalog.csv"));
        check("каталог: 9 книг", books.size() == 9);
        check("каталог: назва з комою й лапками",
                books.stream().anyMatch(b -> b.title().equals("Місто, яке читає"))
                        && books.stream().anyMatch(b -> b.title().equals("Книга \"Мрія\"")));
        check("каталог: назва з роздільником «;»",
                books.stream().anyMatch(b -> b.title().equals("Дім; сад і город")));
        check("каталог: обидва підтипи",
                books.stream().map(Book::kind).distinct().count() == 2);
        String head = CatalogLoader.HEADER + "\n";
        expect("каталог: хибний заголовок", () -> CatalogLoader.load(
                write(tmp, "c1.csv", "a;b\n")), CsvExportException.class, null);
        expect("каталог: хибна кількість полів", () -> CatalogLoader.load(
                write(tmp, "c2.csv", head + "printed;a;b\n")), CsvExportException.class, null);
        expect("каталог: невідомий вид", () -> CatalogLoader.load(
                write(tmp, "c3.csv", head + "paper;T;A;2000;1;G;1\n")),
                CsvExportException.class, IllegalArgumentException.class);
        expect("каталог: хибне число", () -> CatalogLoader.load(
                write(tmp, "c4.csv", head + "printed;T;A;abc;1;G;1\n")),
                CsvExportException.class, NumberFormatException.class);
        expect("каталог: хибний рік", () -> CatalogLoader.load(
                write(tmp, "c5.csv", head + "printed;T;A;1000;1;G;1\n")),
                CsvExportException.class, IllegalArgumentException.class);
    }

    static void integration(Path tmp) throws Exception {
        StringBuilder out = new StringBuilder();
        StringBuilder err = new StringBuilder();
        Path exported = tmp.resolve("export.csv");
        int code = run(new String[] {"--export", exported.toString()}, out, err);
        check("--export: код 0", code == 0 && err.length() == 0);
        check("--export: 9 записів і round-trip",
                out.toString().equals("Експортовано записів: 9\nRound-trip: списки рівні\n"));
        check("--export збігається з baseline/lab05-export.csv",
                Files.readString(exported, StandardCharsets.UTF_8).equals(
                        Files.readString(Path.of("baseline", "lab05-export.csv"),
                                StandardCharsets.UTF_8)));

        String catalogText = Files.readString(Path.of("data", "catalog.csv"),
                StandardCharsets.UTF_8);
        Path changed = write(tmp, "changed.csv",
                catalogText + "electronic;Новинка з іншого каталогу;Новий Автор;2025;77;Фантастика;99.00\n");
        out.setLength(0);
        Path exported2 = tmp.resolve("export2.csv");
        code = run(new String[] {"--catalog", changed.toString(), "--export",
                exported2.toString()}, out, err);
        String text2 = Files.readString(exported2, StandardCharsets.UTF_8);
        check("експорт бере дані з каталогу, а не зі статичного набору",
                code == 0 && out.toString().startsWith("Експортовано записів: 10")
                        && text2.contains("Новинка з іншого каталогу"));

        out.setLength(0);
        code = run(new String[] {"--import", exported.toString()}, out, err);
        check("--import: 9 записів",
                code == 0 && out.toString().startsWith("Імпортовано записів: 9\n"));

        out.setLength(0);
        run(new String[] {"--find", "коваль"}, out, err);
        check("--find без урахування регістру", out.toString().startsWith("Знайдено: 2\n"));
        out.setLength(0);
        run(new String[] {"--queries"}, out, err);
        check("--queries збігається з baseline/lab05-queries.txt",
                out.toString().equals(Files.readString(Path.of("baseline", "lab05-queries.txt"),
                        StandardCharsets.UTF_8)));
        out.setLength(0);
        run(new String[0], out, err);
        check("звіт за замовчуванням збігається з baseline/lab05-report.txt",
                out.toString().equals(Files.readString(Path.of("baseline", "lab05-report.txt"),
                        StandardCharsets.UTF_8)));

        err.setLength(0);
        check("невідомий параметр: код 2", run(new String[] {"--abc"}, out, err) == 2);
        check("--export без файла: код 2", run(new String[] {"--export"}, out, err) == 2);
        err.setLength(0);
        code = run(new String[] {"--import", tmp.resolve("missing.csv").toString()}, out, err);
        check("відсутній файл: код 1, причина NoSuchFileException",
                code == 1 && err.toString().contains("Причина: java.nio.file.NoSuchFileException"));
    }

    static void negative(Path tmp) throws Exception {
        String head = "автор,жанр,сторінки,назва,рік\n";
        expect("порожній файл", () -> BookCsvImporter.read(write(tmp, "n1.csv", "")),
                CsvExportException.class, null);
        expect("хибний заголовок", () -> BookCsvImporter.read(write(tmp, "n2.csv", "a,b\n")),
                CsvExportException.class, null);
        expect("хибна кількість полів",
                () -> BookCsvImporter.read(write(tmp, "n3.csv", head + "A,G,5\n")),
                CsvExportException.class, null);
        expect("хибне число", () -> BookCsvImporter.read(
                write(tmp, "n4.csv", head + "A,G,abc,T,2000\n")),
                CsvExportException.class, NumberFormatException.class);
        expect("хибний рік", () -> BookCsvImporter.read(
                write(tmp, "n5.csv", head + "A,G,5,T,3000\n")),
                CsvExportException.class, IllegalArgumentException.class);
        expect("незакриті лапки", () -> BookCsvImporter.read(
                write(tmp, "n6.csv", head + "A,G,5,\"T,2000\n")),
                CsvExportException.class, null);
        expect("файла немає", () -> BookCsvImporter.read(tmp.resolve("none.csv")),
                CsvExportException.class, NoSuchFileException.class);
        expect("запис у каталог", () -> new CsvExporter<>(BookRecord.class).write(tmp,
                new ArrayList<BookRecord>()), CsvExportException.class, java.io.IOException.class);
    }
}
