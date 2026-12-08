import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Ручна самоперевірка лабораторної №5 (JUnit на рівні 1 не використовується).
 * Запускати з кореня проєкту (шляхи data/ і baseline/).
 */
public final class Lab05Check {

    private static int total;
    private static int failed;

    private Lab05Check() {
    }

    /** Допоміжний клас іншого домену: LocalDate, enum, int, поле без анотації. */
    private enum Kind { A, B }

    private static final class Sample {
        @CsvColumn("дата")
        private final LocalDate date;
        @CsvColumn("вид")
        private final Kind kind;
        @CsvColumn("к-сть")
        private final int count;
        @CsvColumn("примітка")
        private final String note;
        private final String hidden = "не експортується";
        @CsvColumn("статичне")
        private static final String STATIC_FIELD = "ні";

        Sample(LocalDate date, Kind kind, int count, String note) {
            this.date = date;
            this.kind = kind;
            this.count = count;
            this.note = note;
        }
    }

    private static final class Plain {
        private final String value = "x";
    }

    private static final class Duplicate {
        @CsvColumn("однакова")
        private final String a = "1";
        @CsvColumn("однакова")
        private final String b = "2";
    }

    private static void check(boolean condition, String name) {
        total++;
        if (!condition) {
            failed++;
            System.out.println("ПОМИЛКА: " + name);
        }
    }

    /** Повертає виняток, який кидає дія, або {@code null}. */
    private static CsvExportException failure(CsvAction action) {
        try {
            action.run();
            return null;
        } catch (CsvExportException e) {
            return e;
        }
    }

    private interface CsvAction {
        void run() throws CsvExportException;
    }

    private static BookRecord rec(String title, String author, int year, int pages, String genre) {
        return new BookRecord(title, author, year, pages, genre);
    }

    private static List<BookRecord> importText(Path dir, String text) throws CsvExportException {
        Path file = dir.resolve("in.csv");
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
        return BookCsvImporter.read(file);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("lab05");

        // ---- Repository<T> ----
        Repository<BookRecord> repo = new Repository<>();
        BookRecord first = rec("Кобзар", "Тарас Шевченко", 1840, 300, "Поезія");
        BookRecord second = rec("Місто", "Валер'ян Підмогильний", 1928, 320, "Роман");
        repo.add(first);
        List<BookRecord> snapshot = repo.all();
        repo.add(second);
        check(snapshot.size() == 1 && repo.size() == 2, "знімок не змінюється після add");
        boolean immutable = false;
        try {
            snapshot.add(second);
        } catch (UnsupportedOperationException e) {
            immutable = true;
        }
        check(immutable, "знімок незмінний");
        check(repo.find(r -> r.getGenre().equals("Роман")).equals(List.of(second)), "find зі збігом");
        check(repo.find(r -> r.getYear() > 3000).isEmpty(), "find без збігів");
        check(repo.find(r -> true).equals(List.of(first, second)), "find зберігає порядок додавання");
        Predicate<Object> anything = o -> o != null;
        check(repo.find(anything).size() == 2, "Predicate<? super T> приймає Predicate<Object>");
        boolean npe = false;
        try {
            repo.add(null);
        } catch (NullPointerException e) {
            npe = true;
        }
        check(npe, "add(null) відхиляється");

        // ---- Анотація ----
        check(CsvColumn.class.getAnnotation(Retention.class).value() == RetentionPolicy.RUNTIME, "анотація RUNTIME");
        check(CsvColumn.class.getAnnotation(Target.class).value()[0] == ElementType.FIELD, "анотація для полів");

        // ---- Заголовок і порядок стовпців ----
        CsvExporter<BookRecord> exporter = new CsvExporter<>(BookRecord.class);
        check("автор,жанр,сторінки,назва,рік".equals(exporter.header()), "заголовок BookRecord");
        check(exporter.toCsv(List.of()).equals("автор,жанр,сторінки,назва,рік\n"), "порожній список: лише заголовок");

        // ---- Універсальність: інший клас ----
        CsvExporter<Sample> sampleExporter = new CsvExporter<>(Sample.class);
        check("к-сть,дата,вид,примітка".equals(sampleExporter.header()), "інший клас: порядок за Java-іменем");
        String sampleCsv = sampleExporter.toCsv(List.of(new Sample(LocalDate.of(2024, 5, 17), Kind.B, 7, "x,y")));
        check(sampleCsv.equals("к-сть,дата,вид,примітка\n7,2024-05-17,B,\"x,y\"\n"), "інший клас: LocalDate, int, enum");
        check(!sampleCsv.contains("не експортується"), "поле без анотації не експортується");
        check(!sampleCsv.contains("статичне"), "статичне поле не експортується");

        // ---- Екранування ----
        check("звичайне".equals(CsvExporter.escape("звичайне")), "без спецсимволів значення не змінюється");
        check("\"a,b\"".equals(CsvExporter.escape("a,b")), "кома");
        check("\"a \"\"b\"\"\"".equals(CsvExporter.escape("a \"b\"")), "лапки подвоюються");
        check("\"a\nb\"".equals(CsvExporter.escape("a\nb")), "перенесення рядка");
        check("a,b,c".split(",").length == 3 && "\"a,b\",c".split(",").length == 3,
                "наївний split(\",\") помилково ділить значення з комою");
        check(CsvParser.parse("\"a,b\",c\n").get(0).equals(List.of("a,b", "c")), "парсер не ділить кому в лапках");
        check(CsvParser.parse("a,b\r\nc,d\r\n").equals(List.of(List.of("a", "b"), List.of("c", "d"))), "\\r\\n");
        check(CsvParser.parse("a,,c\n").get(0).equals(List.of("a", "", "c")), "порожнє поле");
        check(CsvParser.parse("\"x\ny\",z").get(0).equals(List.of("x\ny", "z")), "перенесення рядка в лапках");
        check(CsvParser.parse("").isEmpty(), "порожній текст — порожній результат");

        // ---- Round-trip: шість записів ----
        List<BookRecord> originals = List.of(
                rec("Місто, яке читає", "Олена Коваль", 2022, 320, "Роман"),
                rec("Книга \"Мрія\"", "Андрій Петренко", 2019, 180, "Поезія"),
                rec("Рядок перший\nрядок другий", "Автор, Другий \"Мері\"", 1450, 1, "Повість"),
                rec("Остання", "Автор", 2100, 999, "Роман"),
                rec("Тигролови", "Іван Багряний", 2021, 350, "Роман"),
                rec("Кобзар", "Тарас Шевченко", 1840, 300, "Поезія"));
        Path file = dir.resolve("roundtrip.csv");
        exporter.write(file, originals);
        List<BookRecord> restored = BookCsvImporter.read(file);
        check(restored.size() == 6, "round-trip: 6 відновлених об'єктів");
        check(originals.equals(restored), "round-trip: equals списків");
        long physicalLines = Files.readAllLines(file, StandardCharsets.UTF_8).size();
        check(physicalLines == 8, "8 фізичних рядків: заголовок, 6 записів і перенесення в назві");
        check(Files.readString(file, StandardCharsets.UTF_8).contains("\"Книга \"\"Мрія\"\"\""), "лапки в файлі подвоєно");
        exporter.write(file, List.of());
        check(BookCsvImporter.read(file).isEmpty(), "порожній набір: лише заголовок, 0 записів");

        // ---- Еталонний файл і дані ----
        List<String> lines = Files.readAllLines(Path.of("data/input-lab05.csv"), StandardCharsets.UTF_8);
        CatalogReport.LoadResult loaded = CatalogReport.load(lines);
        Repository<BookRecord> fromCatalog = new Repository<>();
        for (Book book : loaded.books()) {
            fromCatalog.add(BookRecord.from(book));
        }
        check(loaded.errors().isEmpty() && fromCatalog.size() == 6, "input-lab05.csv: 6 коректних записів");
        String expected = Files.readString(Path.of("baseline/lab05-export.csv"), StandardCharsets.UTF_8);
        check(exporter.toCsv(fromCatalog.all()).equals(expected), "експорт збігається з baseline/lab05-export.csv");
        check(expected.startsWith("автор,жанр,сторінки,назва,рік\nОлена Коваль,Роман,320,\"Місто, яке читає\",2022\n"),
                "еталон: заголовок і екранований рядок");
        check(BookCsvImporter.read(Path.of("baseline/lab05-export.csv")).equals(fromCatalog.all()),
                "імпорт еталона дорівнює експортованому");

        // ---- Негативні випадки (з типом cause) ----
        CsvExportException e;
        e = failure(() -> importText(dir, ""));
        check(e != null && e.getCause() == null && e.getMessage().startsWith("Порожній CSV"), "порожній файл");
        e = failure(() -> importText(dir, "а,б,в\n"));
        check(e != null && e.getMessage().startsWith("Заголовок має бути"), "хибний заголовок");
        e = failure(() -> importText(dir, "автор,жанр,сторінки,назва,рік\nА,Б,3\n"));
        check(e != null && e.getMessage().equals("Запис 1: очікується 5 полів, знайдено 3") && e.getCause() == null,
                "хибна кількість полів");
        e = failure(() -> importText(dir, "автор,жанр,сторінки,назва,рік\nА,Б,abc,Т,2000\n"));
        check(e != null && e.getCause() instanceof NumberFormatException && e.getMessage().startsWith("Запис 1:"),
                "хибне число: cause NumberFormatException");
        e = failure(() -> importText(dir, "автор,жанр,сторінки,назва,рік\nА,Б,5,Т,2000\nА,Б,5,Т,3000\n"));
        check(e != null && e.getCause() instanceof IllegalArgumentException && e.getMessage().startsWith("Запис 2:")
                && e.getMessage().contains("Рік має бути"), "хибний рік: номер запису й cause IllegalArgumentException");
        e = failure(() -> importText(dir, "автор,жанр,сторінки,назва,рік\nА,Б,0,Т,2000\n"));
        check(e != null && e.getMessage().contains("Кількість сторінок має бути більшою за 0."), "0 сторінок");
        e = failure(() -> importText(dir, "автор,жанр,сторінки,назва,рік\n\"А,Б,5,Т,2000\n"));
        check(e != null && e.getMessage().equals("Не закрито лапки у CSV.") && e.getCause() == null, "незакриті лапки");
        e = failure(() -> BookCsvImporter.read(dir.resolve("немає.csv")));
        check(e != null && e.getCause() instanceof IOException, "файла немає: cause IOException");
        e = failure(() -> exporter.write(dir, originals));
        check(e != null && e.getCause() instanceof IOException, "запис у каталог: cause IOException");
        e = failure(() -> new CsvExporter<>(Plain.class));
        check(e != null && e.getMessage().contains("Plain") && e.getMessage().contains("@CsvColumn"),
                "клас без анотацій");
        e = failure(() -> new CsvExporter<>(Duplicate.class));
        check(e != null && e.getMessage().contains("повторюється"), "повторювана назва стовпця");

        // ---- Валідація BookRecord ----
        List<Runnable> bad = new ArrayList<>();
        bad.add(() -> rec("", "А", 2000, 5, "Ж"));
        bad.add(() -> rec("Т", "  ", 2000, 5, "Ж"));
        bad.add(() -> rec("Т", "А", 1449, 5, "Ж"));
        bad.add(() -> rec("Т", "А", 2101, 5, "Ж"));
        bad.add(() -> rec("Т", "А", 2000, 0, "Ж"));
        bad.add(() -> rec("Т", "А", 2000, 5, ""));
        int rejected = 0;
        for (Runnable action : bad) {
            try {
                action.run();
            } catch (IllegalArgumentException ex) {
                rejected++;
            }
        }
        check(rejected == bad.size(), "BookRecord відхиляє хибні значення");
        check(rec("Т", "А", 1450, 1, "Ж").equals(rec("Т", "А", 1450, 1, "Ж")), "equals за всіма полями");
        check(!rec("Т", "А", 1450, 1, "Ж").equals(rec("Т", "А", 1451, 1, "Ж")), "інший рік — нерівні");
        check(rec("Т", "А", 1450, 1, "Ж").hashCode() == rec("Т", "А", 1450, 1, "Ж").hashCode(), "hashCode рівних");

        // ---- Моделі лабораторних №1–4 не змінилися ----
        CatalogReport.LoadResult lab04 = CatalogReport.load(
                Files.readAllLines(Path.of("data/input-lab04.csv"), StandardCharsets.UTF_8));
        String lab04Text = CatalogReport.build(lab04) + CatalogReport.buildQueries(lab04.books(), "Кобзар");
        check(lab04Text.equals(Files.readString(Path.of("baseline/lab04-queries-report.txt"), StandardCharsets.UTF_8)),
                "розділ запитів збігається з еталоном лабораторної №4");
        String lab02 = CatalogReport.build(CatalogReport.load(
                Files.readAllLines(Path.of("data/input.csv"), StandardCharsets.UTF_8)));
        check(lab02.equals(Files.readString(Path.of("baseline/lab02-report.txt"), StandardCharsets.UTF_8)),
                "звіт збігається з еталоном лабораторної №2");

        if (failed == 0) {
            System.out.println("Усі перевірки пройдено (" + total + " перевірок).");
        } else {
            System.out.println("Не пройдено: " + failed + " з " + total + ".");
            System.exit(1);
        }
    }
}
