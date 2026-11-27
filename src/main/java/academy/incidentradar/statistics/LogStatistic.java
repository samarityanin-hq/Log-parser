package academy.incidentradar.statistics;

import java.util.SequencedMap;

public record LogStatistic(
        long totalRequestsCount,
        SequencedMap<Integer, Integer> codesDistribution,
        SequencedMap<String, Integer> topResources,
        SequencedMap<String, Integer> uniqueProtocols,
        SequencedMap<String, Integer> weekRequestDistribution,
        double average,
        long max,
        long p95) {}
