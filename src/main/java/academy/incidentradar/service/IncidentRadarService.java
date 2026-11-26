package academy.incidentradar.service;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.report.Report;
import academy.incidentradar.report.ReportFormat;
import academy.incidentradar.report.formatters.ReportHandler;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.statistics.IntermediateResult;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatCalculator;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

public final class IncidentRadarService {
    private IncidentRadarService() {}

    public static LogStatistic analyze(List<String> paths, @Nullable LocalDate from, @Nullable LocalDate to)
            throws IOException, InterruptedException {

        List<InputSource> sources = new ArrayList<>();
        List<IntermediateResult> results = new ArrayList<>();
        for (String p : paths) {
            sources.add(InputSource.parse(p));
        }

        for (InputSource s : sources) {
            results.add(LogParser.parse(s, from, to));
        }
        return StatCalculator.toReport(results);
    }

    public static String toString(ReportFormat format, Report report) throws JsonProcessingException {
        ReportHandler render = ReportFormat.toRender(format);
        return render.render(report);
    }

    public static void save(String formattedData, File file) throws IOException {
        Path path = file.toPath().toAbsolutePath();
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, formattedData, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    }
}
