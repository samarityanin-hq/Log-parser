package academy.incidentradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.parser.LogRecord;
import academy.incidentradar.report.ComparisonReport;
import academy.incidentradar.report.formatters.ComparingReport;
import academy.incidentradar.statistics.LogStatistic;
import academy.incidentradar.statistics.StatAccumulator;
import academy.incidentradar.statistics.StatCalculator;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Бонус: Markdown-отчёт со сравнением двух периодов. */
@DisplayName("Бонус: сравнение двух периодов")
class ComparisonFormatterTest {
    private static final LocalDateTime TIME = LocalDateTime.of(2025, 3, 3, 12, 0);

    @Test
    @DisplayName("Изменения считаются как B - A: числа, проценты, нулевая база и ресурсы вне топа")
    void differencesAreCountedAsSecondMinusFirst() {
        StatAccumulator first = new StatAccumulator();
        add(first, 2, 200, "/a", 100);
        add(first, 1, 404, "/b", 100);
        add(first, 1, 500, "/c", 100);

        StatAccumulator second = new StatAccumulator();
        add(second, 4, 200, "/a", 200);
        add(second, 1, 404, "/b", 200);
        add(second, 1, 301, "/d", 200);

        List<String> lines = render(first, second).lines().toList();

        // общие показатели
        assertThat(lines).contains("| Всего запросов | 4 | 6 | +2 | +50.00% |");
        assertThat(lines).contains("| Средний размер ответа, байт | 100.00 | 200.00 | +100.00 | +100.00% |");
        assertThat(lines).contains("| Максимальный размер ответа, байт | 100 | 200 | +100 | +100.00% |");
        assertThat(lines).contains("| p95 размера ответа, байт | 100 | 200 | +100 | +100.00% |");
        // коды: рост, появление с нуля (процент не определён), без изменений, исчезновение
        assertThat(lines).contains("| 200 OK | 2 | 4 | +2 | +100.00% |");
        assertThat(lines).contains("| 301 Moved Permanently | 0 | 1 | +1 | — |");
        assertThat(lines).contains("| 404 Not Found | 1 | 1 | 0 | 0.00% |");
        assertThat(lines).contains("| 500 Internal Server Error | 1 | 0 | -1 | -100.00% |");
        // ресурсы: если ресурса нет в топе периода, число неизвестно и изменение не считается
        assertThat(lines).contains("| /a | 2 | 4 | +2 | +100.00% |");
        assertThat(lines).contains("| /b | 1 | 1 | 0 | 0.00% |");
        assertThat(lines).contains("| /c | 1 | — | — | — |");
        assertThat(lines).contains("| /d | — | 1 | — | — |");
        // протоколы
        assertThat(lines).contains("| HTTP/1.1 | 4 | 6 | +2 | +50.00% |");
    }

    @Test
    @DisplayName("Отчёт содержит заголовок, подписи периодов и разделы")
    void reportHasHeaderLabelsAndSections() {
        StatAccumulator first = new StatAccumulator();
        add(first, 1, 200, "/a", 100);
        StatAccumulator second = new StatAccumulator();
        add(second, 1, 200, "/a", 100);

        String md = render(first, second);

        assertThat(md).startsWith("# Сравнение периодов");
        assertThat(md).contains("2025-03-01 — 2025-03-02").contains("2025-03-03 — 2025-03-04");
        assertThat(md)
                .contains("## Общие показатели")
                .contains("## Коды ответа")
                .contains("## Топ ресурсов")
                .contains("## Протоколы")
                .contains("## Использованные файлы");
    }

    @Test
    @DisplayName("Символ | в имени ресурса экранируется и не ломает таблицу")
    void pipeInResourceIsEscaped() {
        StatAccumulator first = new StatAccumulator();
        add(first, 1, 200, "/x|y", 100);
        StatAccumulator second = new StatAccumulator();
        add(second, 1, 200, "/x|y", 100);

        assertThat(render(first, second).lines().toList()).contains("| /x\\|y | 1 | 1 | 0 | 0.00% |");
    }

    @Test
    @DisplayName("Пустой период не даёт NaN и не падает")
    void emptyPeriodDoesNotProduceNaN() {
        StatAccumulator first = new StatAccumulator();
        StatAccumulator second = new StatAccumulator();
        add(second, 1, 200, "/a", 100);

        String md = render(first, second);

        assertThat(md).doesNotContain("NaN").doesNotContain("Infinity");
        assertThat(md.lines().toList()).contains("| Всего запросов | 0 | 1 | +1 | — |");
        assertThat(md.lines().toList()).contains("| Средний размер ответа, байт | 0.00 | 100.00 | +100.00 | — |");
    }

    private static String render(StatAccumulator first, StatAccumulator second) {
        LogStatistic a = StatCalculator.toReport(List.of(first.toIntermediateResult()));
        LogStatistic b = StatCalculator.toReport(List.of(second.toIntermediateResult()));
        ComparisonReport report =
                new ComparisonReport("2025-03-01 — 2025-03-02", a, "2025-03-03 — 2025-03-04", b, List.of("access.log"));
        return ComparingReport.render(report);
    }

    private static void add(StatAccumulator accumulator, int times, int status, String resource, long bytes) {
        for (int i = 0; i < times; i++) {
            accumulator.accept(
                    new LogRecord("1.1.1.1", "-", TIME, "GET", resource, "HTTP/1.1", status, bytes, "-", "test"));
        }
    }
}
