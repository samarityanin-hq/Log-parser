package academy.incidentradar.statistics;

import academy.incidentradar.parser.LogRecord;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Коллектор для обработки в потоке (Collector.of(...))
public class StatAccumulator {
    private long totalRequests;
    private final Map<Integer, Integer> codesDistribution = new HashMap<>();
    private final Map<String, Integer> resources = new HashMap<>();
    private final Map<String, Integer> uniqueProtocols = new HashMap<>();
    private final Map<String, Integer> weekRequestDistribution = new HashMap<>();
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
        resources.merge(record.resource(), 1, Integer::sum);
        uniqueProtocols.merge(record.protocol(), 1, Integer::sum);
        DayOfWeek day = record.timeLocal().getDayOfWeek();
        String dayName = day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("ru"));
        weekRequestDistribution.merge(dayName, 1, Integer::sum);
    }

    public IntermediateResult toIntermediateResult() {
        return new IntermediateResult(
                totalRequests,
                codesDistribution,
                resources,
                uniqueProtocols,
                weekRequestDistribution,
                totalResponseSize,
                maxResponseSize,
                sizes);
    }
}
