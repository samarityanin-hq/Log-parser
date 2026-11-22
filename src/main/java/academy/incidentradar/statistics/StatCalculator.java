package academy.incidentradar.statistics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.stream.Collectors;

// Утиль класс расчета статистики
public final class StatCalculator {
    private static final int MAX_TOP_RESOURCES = 10;
    private static final double P95 = 0.95;

    private StatCalculator() {}

    public static LogStatistic toReport(List<IntermediateResult> logs) {
        IntermediateResult result = toResult(logs);
        long totalReq = result.totalRequests();
        double average = totalReq == 0
                ? 0.0
                : BigDecimal.valueOf((double) result.totalResponseSize() / totalReq)
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

        LinkedHashMap<Integer, Integer> sortedCodes = result.codesDistribution().entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));

        return new LogStatistic(
                totalReq,
                sortedCodes,
                calculateTopResources(result.topResources()),
                average,
                result.maxResponseSize(),
                calculateP95(result.sizes(), totalReq));
    }

    private static IntermediateResult toResult(List<IntermediateResult> logs) {
        long totalRequests = 0;
        Map<Integer, Integer> codesDistribution = collectCodes(logs);
        Map<String, Integer> topResources = collectResources(logs);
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

        return new IntermediateResult(
                totalRequests, codesDistribution, topResources, totalResponseSize, maxResponseSize, sizes);
    }

    private static LinkedHashMap<Integer, Integer> collectCodes(List<IntermediateResult> logs) {
        return logs.stream()
                .flatMap(l -> l.codesDistribution().entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Integer::sum, LinkedHashMap::new));
    }

    private static LinkedHashMap<String, Integer> collectResources(List<IntermediateResult> logs) {
        return logs.stream()
                .flatMap(l -> l.topResources().entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Integer::sum, LinkedHashMap::new));
    }

    // топ 10 ресурсов
    private static SequencedMap<String, Integer> calculateTopResources(Map<String, Integer> rawStats) {
        return rawStats.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(MAX_TOP_RESOURCES)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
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
