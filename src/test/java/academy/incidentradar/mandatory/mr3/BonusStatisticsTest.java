package academy.incidentradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.parser.LogRecord;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.statistics.IntermediateResult;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatAccumulator;
import academy.incidentradar.statistics.StatCalculator;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Бонусные показатели: уникальные протоколы и распределение запросов по дням недели. */
@DisplayName("Бонусы: протоколы и дни недели")
class BonusStatisticsTest {
    private static final String BOTH_DAYS = "samples/logs/access-*.log";
    /** 1500 записей, 3-9 марта 2025 (понедельник-воскресенье): 270, 330, 240, 210, 180, 150, 120. */
    private static final String WEEKDAYS_LOG = "samples/logs/weekdays-2025-03-random.log";

    private static final LocalDate MONDAY = LocalDate.of(2025, 3, 3);

    @Test
    @DisplayName("Протоколы считаются по каждому значению: HTTP/1.1 и HTTP/2.0")
    void protocolsAreCountedPerValue() throws IOException, InterruptedException {
        LogStatistic stat = statistic(null, null, BOTH_DAYS);

        assertThat(stat.uniqueProtocols()).isEqualTo(Map.of("HTTP/1.1", 2544, "HTTP/2.0", 456));
    }

    @Test
    @DisplayName("Файл с разными днями недели: распределение по дням и общая статистика")
    void weekdaysSampleHasExpectedStatistics() throws IOException, InterruptedException {
        LogStatistic stat = statistic(null, null, WEEKDAYS_LOG);

        assertThat(stat.totalRequestsCount()).isEqualTo(1500);
        // порядок: понедельник, вторник, ..., воскресенье
        assertThat(List.copyOf(stat.weekRequestDistribution().values()))
                .containsExactly(270, 330, 240, 210, 180, 150, 120);
        assertThat(stat.uniqueProtocols()).isEqualTo(Map.of("HTTP/1.1", 1262, "HTTP/2.0", 238));
        assertThat(stat.average()).isCloseTo(2320.81, within(0.01));
        assertThat(stat.max()).isEqualTo(13145);
        assertThat(stat.p95()).isEqualTo(5836);
    }

    @Test
    @DisplayName("Фильтр дат работает и для распределения по дням недели")
    void dateFilterAppliesToWeekdayDistribution() throws IOException, InterruptedException {
        // среда (240) и четверг (210)
        LogStatistic stat = statistic(LocalDate.of(2025, 3, 5), LocalDate.of(2025, 3, 6), WEEKDAYS_LOG);

        assertThat(stat.totalRequestsCount()).isEqualTo(450);
        assertThat(List.copyOf(stat.weekRequestDistribution().values())).containsExactly(240, 210);
    }

    @Test
    @DisplayName("Дни недели идут от понедельника к воскресенью, а не по убыванию количества")
    void weekdaysAreOrderedFromMondayToSunday() {
        // количество запросов по дням: пн 1, вт 5, ср 3, чт 7, пт 2, сб 6, вс 4
        int[] counts = {1, 5, 3, 7, 2, 6, 4};
        StatAccumulator accumulator = new StatAccumulator();
        for (int day = 0; day < counts.length; day++) {
            for (int i = 0; i < counts[day]; i++) {
                accumulator.accept(record("/a", MONDAY.plusDays(day).atTime(12, 0)));
            }
        }

        LogStatistic stat = StatCalculator.toReport(List.of(accumulator.toIntermediateResult()));

        assertThat(List.copyOf(stat.weekRequestDistribution().values())).containsExactly(1, 5, 3, 7, 2, 6, 4);
    }

    @Test
    @DisplayName("Ресурсы с равным числом запросов упорядочены по имени, порядок не зависит от HashMap")
    void topResourcesWithEqualCountAreOrderedByName() {
        StatAccumulator accumulator = new StatAccumulator();
        for (String resource : List.of("/b", "/b", "/a", "/a", "/c")) {
            accumulator.accept(record(resource, MONDAY.atTime(12, 0)));
        }

        LogStatistic stat = StatCalculator.toReport(List.of(accumulator.toIntermediateResult()));

        assertThat(List.copyOf(stat.topResources().keySet())).containsExactly("/a", "/b", "/c");
    }

    private static LogRecord record(String resource, LocalDateTime time) {
        return new LogRecord("1.1.1.1", "-", time, "GET", resource, "HTTP/1.1", 200, 100, "-", "test");
    }

    private static LogStatistic statistic(LocalDate from, LocalDate to, String... paths)
            throws IOException, InterruptedException {
        List<IntermediateResult> parts = new ArrayList<>();
        for (String path : paths) {
            parts.add(LogParser.parse(InputSource.parse(path), from, to));
        }
        return StatCalculator.toReport(parts);
    }
}
