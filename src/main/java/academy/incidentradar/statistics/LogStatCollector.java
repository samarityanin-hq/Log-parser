package academy.incidentradar.statistics;

import academy.incidentradar.parser.LogRecord;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

// Коллектор для обработки в потоке (Collector.of(...))
public class LogStatCollector {
    private long totalRequests;
    private final Map<Integer, Integer> codesDistribution = new HashMap<>();
    private final Map<String, Integer> topResources = new HashMap<>();
    private long totalResponseSize;
    private long maxResponseSize;
    private long[] sizes = new long[1024];

    public void accept(LogRecord record) {
        totalRequests++;
        totalResponseSize += record.bodyBytesSent();

        if (maxResponseSize < record.bodyBytesSent()) {
            maxResponseSize = record.bodyBytesSent();
        }

        if (totalRequests > sizes.length) {
            sizes = Arrays.copyOf(sizes, sizes.length * 2);
        }
        sizes[Math.toIntExact(totalRequests) - 1] = record.bodyBytesSent();

        codesDistribution.merge(record.status(), 1, Integer::sum);
        topResources.merge(record.resource(), 1, Integer::sum);
    }

    public LogStatistic toReport() {
        double averageResponseSize = (double) totalResponseSize / totalRequests;

        LinkedHashMap<Integer, Integer> sortedCodes = codesDistribution.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));

        return new LogStatistic(
                totalRequests,
                sortedCodes,
                StatsCalculator.calculateTopResources(topResources),
                averageResponseSize,
                maxResponseSize,
                StatsCalculator.calculateP95(sizes, totalRequests));
    }
}
