package academy.incidentradar.report;

import academy.incidentradar.statistics.LogStatistic;
import java.util.List;

public record Report(LogStatistic statistic, List<String> files) {}
