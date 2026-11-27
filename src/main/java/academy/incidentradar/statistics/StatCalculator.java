package academy.incidentradar.statistics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SequencedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

// Утиль класс расчета статистики
public final class StatCalculator {
    private static final int MAX_TOP_RESOURCES = 10;
    private static final double P95 = 0.95;

    private StatCalculator() {}

    public static LogStatistic toReport(List<IntermediateResult> logs) {
        long totalRequests = 0;
        long totalResponseSize = 0;
        long maxResponseSize = 0;
        long[] sizes = logs.stream()
                .flatMapToLong(arr -> Arrays.stream(Arrays.copyOf(arr.sizes(), Math.toIntExact(arr.totalRequests()))))
                .toArray();

        for (IntermediateResult log : logs) {
            totalRequests += log.totalRequests();
            totalResponseSize += log.totalResponseSize();
            if (maxResponseSize < log.maxResponseSize()) {
                maxResponseSize = log.maxResponseSize();
            }
        }
        double average = totalRequests == 0
                ? 0.0
                : BigDecimal.valueOf((double) totalResponseSize / totalRequests)
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

        return new LogStatistic(
                totalRequests,
                new TreeMap<>(collectMap(logs, IntermediateResult::codesDistribution)),
                calculateTopResources(collectMap(logs, IntermediateResult::topResources)),
                new TreeMap<>(collectMap(logs, IntermediateResult::uniqueProtocols)),
                calculateWeekRequestDistribution(collectMap(logs, IntermediateResult::weekRequestDistribution)),
                average,
                maxResponseSize,
                calculateP95(sizes, totalRequests));
    }

    private static <K> Map<K, Integer> collectMap(
            List<IntermediateResult> logs, Function<IntermediateResult, Map<K, Integer>> getter) {
        Map<K, Integer> merged = new HashMap<>();
        for (IntermediateResult res : logs) {
            getter.apply(res).forEach((k, count) -> merged.merge(k, count, Integer::sum));
        }
        return merged.entrySet().stream()
                .sorted(Map.Entry.<K, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
    }

    // топ 10 ресурсов
    private static SequencedMap<String, Integer> calculateTopResources(Map<String, Integer> rawStats) {
        return rawStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(MAX_TOP_RESOURCES)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
    }

    private static SequencedMap<String, Integer> calculateWeekRequestDistribution(Map<String, Integer> rawStats) {
        SequencedMap<String, Integer> ordered = new LinkedHashMap<>();
        Locale locale = Locale.forLanguageTag("ru");
        for (DayOfWeek day : DayOfWeek.values()) {
            String dayName = day.getDisplayName(TextStyle.FULL, locale);
            Integer count = rawStats.get(dayName);
            if (count != null) {
                ordered.put(dayName, count);
            }
        }
        return ordered;
    }

    // p95
    private static long calculateP95(long[] sizes, long totalRequests) {
        if (totalRequests == 0) {
            return 0;
        }

        Arrays.sort(sizes, 0, (int) totalRequests);
        int result = (int) Math.ceil(P95 * totalRequests) - 1;
        return sizes[result];
    }
}
