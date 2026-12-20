package ua.lpnu.kzp;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/**
 * Точка входу консольної програми «Доставлення посилок» (варіант 15).
 *
 * <p>Режими: {@code --help}, {@code --version} і звичайний запуск з
 * необов'язковими {@code --input <файл>}, {@code --output <файл>}, {@code --details},
 * {@code --queries}, {@code --find <номер>} та {@code --export <файл>}.
 */
public final class Main {

    /** Код завершення: успіх. */
    public static final int EXIT_OK = 0;
    /** Код завершення: вхідний файл неможливо прочитати або звіт неможливо записати. */
    public static final int EXIT_IO_ERROR = 1;
    /** Код завершення: неправильні аргументи командного рядка. */
    public static final int EXIT_USAGE = 2;
    /** Код завершення: у файлі немає жодного коректного запису. */
    public static final int EXIT_NO_VALID_RECORDS = 3;

    private static final Path DEFAULT_INPUT = Path.of("data", "input.csv");
    private static final Path DEFAULT_OUTPUT = Path.of("out", "report.txt");

    private static final String USAGE = """
            Використання: java -jar cppt-labs-<версія>.jar [--help] [--version] [--input <файл>] [--output <файл>] [--details] [--queries] [--find <номер>] [--export <файл>]
              --help            показати цю довідку
              --version         показати версію і номер збірки
              --input <файл>    вхідний CSV (за замовчуванням data/input.csv)
              --output <файл>   файл звіту (за замовчуванням out/report.txt)
              --details         додати розділ «Вартість і гарантований термін»
              --queries         додати розділ «Запити Stream API»
              --find <номер>    знайти посилку за номером (Optional)
              --export <файл>   зберегти коректні посилки в CSV (UTF-8) і перевірити round-trip
            Формат рядка: id;weightKg;city;deliveryDays;express[;status[;dimensions]]
            Приклад:      UA-1001;2.50;Львів;2;false""";

    /* Забороняє створення екземплярів службового класу. */
    private Main() {
    }

    /**
     * Запускає програму і завершує процес із кодом, відмінним від 0, у разі помилки.
     *
     * @param args аргументи командного рядка
     */
    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != EXIT_OK) {
            System.exit(exitCode);
        }
    }

    /**
     * Виконує програму з указаними потоками виводу; метод зручно викликати з тестів.
     *
     * @param args аргументи командного рядка
     * @param out потік для звіту та довідки
     * @param err потік для повідомлень про помилки
     * @return код завершення ({@link #EXIT_OK}, {@link #EXIT_IO_ERROR},
     *         {@link #EXIT_USAGE} або {@link #EXIT_NO_VALID_RECORDS})
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        // --version перевіряється першим, до розбору інших аргументів.
        if (args.length == 1 && "--version".equals(args[0])) {
            out.printf("%s%n", BuildInfo.version());
            return EXIT_OK;
        }

        Path input = DEFAULT_INPUT;
        Path output = DEFAULT_OUTPUT;
        boolean details = false;
        boolean queries = false;
        String findId = null;
        Path export = null;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--help" -> {
                    out.printf("%s%n", USAGE);
                    return EXIT_OK;
                }
                case "--details" -> details = true;
                case "--queries" -> queries = true;
                case "--find" -> {
                    if (i + 1 >= args.length || args[i + 1].isBlank()) {
                        err.printf("Помилка: після --find потрібно вказати номер посилки%n");
                        return EXIT_USAGE;
                    }
                    i++;
                    findId = args[i];
                }
                case "--export" -> {
                    if (i + 1 >= args.length || args[i + 1].isBlank()) {
                        err.printf("Помилка: після --export потрібно вказати шлях до CSV-файла%n");
                        return EXIT_USAGE;
                    }
                    i++;
                    export = Path.of(args[i]);
                }
                case "--input", "--output" -> {
                    if (i + 1 >= args.length || args[i + 1].isBlank()) {
                        err.printf("Помилка: після %s потрібно вказати шлях до файла%n", arg);
                        return EXIT_USAGE;
                    }
                    i++;
                    if ("--input".equals(arg)) {
                        input = Path.of(args[i]);
                    } else {
                        output = Path.of(args[i]);
                    }
                }
                default -> {
                    err.printf("Помилка: невідомий аргумент '%s'%n%s%n", arg, USAGE);
                    return EXIT_USAGE;
                }
            }
        }
        return process(input, output, new Sections(details, queries, findId, export), out, err);
    }

    /* Читає вхід, обчислює показники, друкує й зберігає один і той самий текст звіту. */
    private static int process(Path input, Path output, Sections sections, PrintStream out,
                               PrintStream err) {
        List<String> lines;
        try {
            lines = FileReport.readLines(input);
        } catch (NoSuchFileException exception) {
            err.printf("Помилка: файл не знайдено: %s%n", input);
            return EXIT_IO_ERROR;
        } catch (IOException exception) {
            err.printf("Помилка читання %s: %s%n", input, exception.getMessage());
            return EXIT_IO_ERROR;
        }

        ParcelStatistics statistics = ParcelProcessor.process(lines);
        String report = ReportFormatter.format(statistics, String.valueOf(input));
        // Без --details, --queries, --find і --export звіт побайтово збігається з попередніми версіями.
        if (sections.details()) {
            report = report + ReportFormatter.formatDetails(statistics);
        }
        if (sections.queries()) {
            report = report + ReportFormatter.formatQueries(statistics);
        }
        if (sections.findId() != null) {
            report = report + ReportFormatter.formatSearch(statistics, sections.findId());
        }
        if (sections.export() != null) {
            List<ParcelRecord> records = statistics.parcels().stream()
                    .map(ParcelRecord::from)
                    .toList();
            try {
                ParcelCsvStore.RoundTrip check = ParcelCsvStore.exportAndVerify(sections.export(), records);
                report = report + ReportFormatter.formatExport(String.valueOf(sections.export()), check);
            } catch (DataStorageException exception) {
                // Повідомлення операції + першопричина: жодна з них не губиться.
                err.printf("Помилка CSV-експорту: %s%s%n", exception.getMessage(),
                        exception.getCause() == null ? "" : " (причина: " + exception.getCause() + ")");
                return EXIT_IO_ERROR;
            }
        }
        out.print(report);

        try {
            FileReport.writeReport(output, report);
        } catch (IOException exception) {
            err.printf("Помилка запису звіту %s: %s%n", output, exception.getMessage());
            return EXIT_IO_ERROR;
        }
        out.printf("Звіт збережено: %s%n", output);

        return statistics.validCount() == 0 ? EXIT_NO_VALID_RECORDS : EXIT_OK;
    }

    /* Додаткові розділи звіту, вибрані аргументами командного рядка. */
    private record Sections(boolean details, boolean queries, String findId, Path export) {
    }
}
