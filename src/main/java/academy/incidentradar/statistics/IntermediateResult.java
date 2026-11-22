package academy.incidentradar.statistics;

import java.util.Map;

public record IntermediateResult(
        long totalRequests,
        Map<Integer, Integer> codesDistribution,
        Map<String, Integer> topResources,
        long totalResponseSize,
        long maxResponseSize,
        long[] sizes) {}
