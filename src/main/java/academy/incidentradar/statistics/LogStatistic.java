package academy.incidentradar.statistics;

import java.util.SequencedMap;

public record LogStatistic(
        long totalRequests,
        SequencedMap<Integer, Integer> codesDistribution,
        SequencedMap<String, Integer> topResources,
        double averageResponseSize,
        long maxResponseSize,
        long p95) {}
