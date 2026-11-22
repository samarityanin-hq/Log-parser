package academy.incidentradar.statistics;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import java.util.stream.Collectors;

// Утиль класс расчета статистики
public final class StatsCalculator {
    private static final int MAX_TOP_RESOURCES = 10;
    private static final double P95 = 0.95;

    private StatsCalculator() {}

    // топ 10 ресурсов
    public static SequencedMap<String, Integer> calculateTopResources(Map<String, Integer> rawStats) {
        return rawStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(MAX_TOP_RESOURCES)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
    }

    // p95
    public static long calculateP95(long[] sizes, long totalRequests) {
        if (totalRequests == 0) {
            return 0;
        }

        Arrays.sort(sizes, 0, (int) totalRequests);
        int result = (int) Math.ceil(P95 * totalRequests) - 1;

        return sizes[result];
    }
}
