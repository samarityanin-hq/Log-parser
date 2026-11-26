package academy.incidentradar.cli;

import academy.incidentradar.report.Report;
import academy.incidentradar.report.ReportFormat;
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

            Report report = new Report(IncidentRadarService.analyze(paths, from, to), paths);
            String formatted = IncidentRadarService.toString(reportFormat, report);

            if (outPath == null) {
                out.println(formatted);
                return 0;
            }

            IncidentRadarService.save(formatted, new File(outPath.toUri()));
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
