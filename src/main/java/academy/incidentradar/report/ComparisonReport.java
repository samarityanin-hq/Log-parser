package academy.incidentradar.report;

import academy.incidentradar.statistics.LogStatistic;
import java.util.List;

public record ComparisonReport(
        String firstLabel, LogStatistic first, String secondLabel, LogStatistic second, List<String> files) {}
