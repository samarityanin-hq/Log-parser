package academy.incidentradar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.statistics.IntermediateResult;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatCalculator;
import academy.incidentradar.validation.UsageException;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Статистика по glob-маске и по нескольким путям должна совпадать с суммарной по всем файлам. */
@DisplayName("Статистика по glob-маске и нескольким путям")
class GlobStatisticsTest {
    private static final Path SAMPLES = Path.of("samples", "logs");
    private static final String DAY_ONE =
            SAMPLES.resolve("access-2025-03-01.log").toString();
    private static final String DAY_TWO =
            SAMPLES.resolve("access-2025-03-02.log").toString();
    private static final String BOTH_DAYS = "samples/logs/access-*.log";
    private static final String ONLY_DAY_ONE = "samples/logs/access-*-01.log";
    private static final String NOTHING = "samples/logs/nothing-*.log";

    @Test
    @DisplayName("Маска по двум файлам: статистика считается по всем 3000 записям")
    void globCoversAllMatchedFiles() throws IOException, InterruptedException {
        LogStatistic stat = statistic(null, null, BOTH_DAYS);

        assertThat(stat.totalRequests()).isEqualTo(3000);
        assertThat(stat.codesDistribution())
                .isEqualTo(Map.of(
                        200, 1767, 301, 109, 304, 332, 400, 131, 401, 85, 403, 55, 404, 240, 429, 60, 500, 153, 502,
                        68));
        assertThat(List.copyOf(stat.topResources().keySet()))
                .containsExactly(
                        "/api/v1/accounts",
                        "/api/v1/cards",
                        "/api/v1/payments",
                        "/api/v1/transfers",
                        "/downloads/product_1",
                        "/downloads/product_2",
                        "/api/v1/statements",
                        "/health",
                        "/api/v1/limits",
                        "/static/app.js");
        assertThat(stat.topResources().firstEntry().getValue()).isEqualTo(581);
        assertThat(stat.averageResponseSize()).isCloseTo(2363.94, within(0.01));
        assertThat(stat.maxResponseSize()).isEqualTo(10891);
        assertThat(stat.p95()).isEqualTo(5450);
    }

    @Test
    @DisplayName("Узкая маска читает только подошедший файл")
    void narrowGlobReadsOnlyMatchedFile() throws IOException, InterruptedException {
        LogStatistic stat = statistic(null, null, ONLY_DAY_ONE);

        assertThat(stat.totalRequests()).isEqualTo(1500);
        assertThat(stat.maxResponseSize()).isEqualTo(7734);
        assertThat(stat.p95()).isEqualTo(5657);
    }

    @Test
    @DisplayName("Маска и те же файлы списком дают одинаковую статистику")
    void globEqualsExplicitPaths() throws IOException, InterruptedException {
        LogStatistic byGlob = statistic(null, null, BOTH_DAYS);
        LogStatistic byList = statistic(null, null, DAY_ONE, DAY_TWO);
        LogStatistic byReversedList = statistic(null, null, DAY_TWO, DAY_ONE);

        assertThat(byList).isEqualTo(byGlob);
        assertThat(byReversedList).isEqualTo(byGlob);
        // p95 нельзя получить из p95 частей: 5657 и 5255 дают 5450 только по объединённым данным
        assertThat(byList.p95()).isEqualTo(5450);
    }

    @Test
    @DisplayName("Фильтр по датам работает поверх маски")
    void dateFilterAppliesToGlob() throws IOException, InterruptedException {
        LogStatistic stat = statistic(LocalDate.of(2025, 3, 2), null, BOTH_DAYS);

        assertThat(stat.totalRequests()).isEqualTo(1500);
        assertThat(stat.maxResponseSize()).isEqualTo(10891);
        assertThat(stat.p95()).isEqualTo(5255);
    }

    @Test
    @DisplayName("Маска без совпадений -> UsageException (exit code 2)")
    void globWithoutMatchesIsUsageError() {
        assertThatThrownBy(() -> LogParser.parse(InputSource.parse(NOTHING), null, null))
                .isInstanceOf(UsageException.class);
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
