package academy.incidentradar.service;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.statistics.IntermediateResult;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatCalculator;
import java.io.IOException;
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
}
