package academy.incidentradar.cli;

import academy.incidentradar.report.ComparisonReport;
import academy.incidentradar.report.Report;
import academy.incidentradar.report.ReportFormat;
import academy.incidentradar.report.formatters.ComparingReport;
import academy.incidentradar.service.IncidentRadarService;
import academy.incidentradar.validation.UsageException;
import academy.incidentradar.validation.Validator;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "incident-radar", description = "Входные параметры утилиты", mixinStandardHelpOptions = true)
public class Cli implements Callable<Integer> {

    @Option(
            names = {"-p", "--path"},
            description = "Файл, glob-маска или URL",
            required = true,
            arity = "1..*")
    private List<String> paths = new ArrayList<>();

    @Option(
            names = {"-f", "--output-format"},
            description = "Формат отчета (json или markdown), по умолчанию json")
    private ReportFormat reportFormat = ReportFormat.JSON;

    @Option(
            names = {"-o", "--output-path"},
            description = "Вывод в stdout если не указан")
    private @Nullable Path outPath;

    @Option(names = "--from", description = "начало границы yyyy-MM-dd", required = false)
    private @Nullable LocalDate from;

    @Option(names = "--to", description = "конец границы yyyy-MM-dd", required = false)
    private @Nullable LocalDate to;

    @Option(names = "--compare-from", description = "начало границы для сравнения периодов")
    private @Nullable LocalDate compareFrom;

    @Option(names = "--compare-to", description = "конец границы для сравнения периодов")
    private @Nullable LocalDate compareTo;

    private final PrintStream out;
    private final PrintStream err;

    public Cli(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    @Override
    public Integer call() {
        try {
            Validator.validateOutput(outPath, reportFormat);
            Validator.validateBorders(from, to);
            Validator.validateBorders(compareFrom, compareTo);

            Report report1 = new Report(IncidentRadarService.analyze(paths, from, to), paths);
            String formatted1 = IncidentRadarService.toString(reportFormat, report1);
            Report report2 = null;
            String compareFormatted = null;

            if (compareFrom != null || compareTo != null) {
                report2 = new Report(IncidentRadarService.analyze(paths, compareFrom, compareTo), paths);
                ComparisonReport comparisonReport = new ComparisonReport(
                        String.format("Первый период: %s - %s", from, to),
                        report1.statistic(),
                        String.format("Второй период: %s - %s", compareFrom, compareTo),
                        report2.statistic(),
                        paths);
                compareFormatted = ComparingReport.render(comparisonReport);
                if (outPath == null) {
                    out.println(compareFormatted);
                    return 0;
                }
                IncidentRadarService.save(compareFormatted, new File(outPath.toUri()));
                return 0;
            }

            if (outPath == null) {
                out.println(formatted1);
                return 0;
            }

            IncidentRadarService.save(formatted1, new File(outPath.toUri()));
            return 0;

        } catch (UsageException | InvalidPathException e) {
            err.println("Некорректное использование: " + e.getMessage());
            return 2;
        } catch (IOException | UncheckedIOException e) {
            err.println("Непредвиденная ошибка: " + e.getMessage());
            return 1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return 1;
        }
    }
}
