package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.parser.LogRecord;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatAccumulator;
import academy.incidentradar.statistics.StatCalculator;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: подсчёт статистики. */
@DisplayName("MR2. Статистика")
class StatisticsTest {
    private static final int TOP_LIMIT = 10;
    private static final int RESOURCES_COUNT = 12;

    @Test
    @DisplayName("Распределение кодов: 200,200,404,500,500,500 -> 200:2, 404:1, 500:3")
    void responseCodesAreCounted() {
        LogStatistic stat = statistic(
                record(200, "/a", 1),
                record(200, "/a", 1),
                record(404, "/a", 1),
                record(500, "/a", 1),
                record(500, "/a", 1),
                record(500, "/a", 1));

        assertThat(stat.totalRequests()).isEqualTo(6);
        assertThat(stat.codesDistribution()).isEqualTo(Map.of(200, 2, 404, 1, 500, 3));
    }

    @Test
    @DisplayName("Top-10 ресурсов отсортирован по убыванию количества")
    void topResourcesAreSortedDescending() {
        List<LogRecord> records = new ArrayList<>();
        // ресурс /r1 встречается 12 раз, /r2 — 11 раз, ..., /r12 — один раз
        for (int i = 1; i <= RESOURCES_COUNT; i++) {
            for (int repeat = 0; repeat < RESOURCES_COUNT + 1 - i; repeat++) {
                records.add(record(200, "/r" + i, 1));
            }
        }
        Collections.shuffle(records, new Random(1));

        LogStatistic stat = statistic(records.toArray(new LogRecord[0]));

        List<String> expectedKeys =
                IntStream.rangeClosed(1, TOP_LIMIT).mapToObj(i -> "/r" + i).toList();
        assertThat(List.copyOf(stat.topResources().keySet())).containsExactlyElementsOf(expectedKeys);
        assertThat(List.copyOf(stat.topResources().values())).isSortedAccordingTo(Comparator.reverseOrder());
        assertThat(stat.topResources().firstEntry().getValue()).isEqualTo(RESOURCES_COUNT);
    }

    @Test
    @DisplayName("Размеры 100..500: average 300, max 500, p95 500")
    void responseSizeStatistics() {
        LogStatistic stat = statisticOfSizes(100, 200, 300, 400, 500);

        assertThat(stat.averageResponseSize()).isEqualTo(300.0);
        assertThat(stat.maxResponseSize()).isEqualTo(500);
        assertThat(stat.p95()).isEqualTo(500);
    }

    @Test
    @DisplayName("Дробные значения округляются до 2 знаков после запятой")
    void fractionalValuesAreRoundedToTwoDecimals() {
        // 5 / 3 = 1.6666... -> 1.67
        assertThat(statisticOfSizes(1, 2, 2).averageResponseSize()).isEqualTo(1.67);
        // 4 / 3 = 1.3333... -> 1.33
        assertThat(statisticOfSizes(1, 1, 2).averageResponseSize()).isEqualTo(1.33);
    }

    @Test
    @DisplayName("Выбранный метод расчёта p95 зафиксирован и воспроизводим")
    void p95MethodIsDocumentedAndStable() {
        // nearest rank: элемент с номером ceil(0.95 * n) в отсортированном списке
        assertThat(statisticOfSizes(LongStream.rangeClosed(1, 20).toArray()).p95())
                .isEqualTo(19);
        assertThat(statisticOfSizes(LongStream.rangeClosed(1, 100).toArray()).p95())
                .isEqualTo(95);

        List<Long> shuffled =
                new ArrayList<>(LongStream.rangeClosed(1, 100).boxed().toList());
        Collections.shuffle(shuffled, new Random(42));
        long[] shuffledSizes = shuffled.stream().mapToLong(Long::longValue).toArray();

        assertThat(statisticOfSizes(shuffledSizes).p95()).isEqualTo(95);
        assertThat(statisticOfSizes(shuffledSizes)).isEqualTo(statisticOfSizes(shuffledSizes));
    }

    @Test
    @DisplayName("Нет ни одной записи: нули, а не NaN и не исключение")
    void emptyInputGivesZeroStatistics() {
        LogStatistic stat = statistic();

        assertThat(stat.totalRequests()).isZero();
        assertThat(stat.averageResponseSize()).isZero();
        assertThat(stat.maxResponseSize()).isZero();
        assertThat(stat.p95()).isZero();
        assertThat(stat.codesDistribution()).isEmpty();
        assertThat(stat.topResources()).isEmpty();
    }

    @Test
    @DisplayName("Ответы нулевого размера учитываются в p95 и среднем")
    void zeroSizedResponsesAreCounted() {
        LogStatistic stat = statisticOfSizes(0, 0, 0, 0, 100);

        assertThat(stat.totalRequests()).isEqualTo(5);
        assertThat(stat.averageResponseSize()).isEqualTo(20.0);
        assertThat(stat.p95()).isEqualTo(100);
    }

    @Test
    @DisplayName("Больше 1024 записей: внутренний буфер размеров растёт без ошибок")
    void manyRecordsAreSupported() {
        LogStatistic stat = statisticOfSizes(LongStream.rangeClosed(1, 5000).toArray());

        assertThat(stat.totalRequests()).isEqualTo(5000);
        assertThat(stat.maxResponseSize()).isEqualTo(5000);
        assertThat(stat.p95()).isEqualTo(4750);
    }

    private static LogRecord record(int status, String resource, long bytes) {
        return new LogRecord(
                "1.1.1.1",
                "-",
                LocalDateTime.of(2025, 3, 1, 12, 0, 0),
                "GET",
                resource,
                "HTTP/1.1",
                status,
                bytes,
                "-",
                "test");
    }

    private static LogStatistic statistic(LogRecord... records) {
        StatAccumulator collector = new StatAccumulator();
        for (LogRecord record : records) {
            collector.accept(record);
        }
        return StatCalculator.toReport(List.of(collector.toIntermediateResult()));
    }

    private static LogStatistic statisticOfSizes(long... sizes) {
        LogRecord[] records =
                LongStream.of(sizes).mapToObj(size -> record(200, "/a", size)).toArray(LogRecord[]::new);
        return statistic(records);
    }
}
