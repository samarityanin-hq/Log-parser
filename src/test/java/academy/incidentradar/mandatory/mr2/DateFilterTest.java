package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.source.InputSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: фильтрация по датам. */
@DisplayName("MR2. Фильтр по датам")
class DateFilterTest {
    /** Два файла сэмплов: 1500 записей за 2025-03-01 и 1500 за 2025-03-02. */
    private static final String BOTH_DAYS = "samples/logs/access-*.log";

    private static final LocalDate MARCH_1 = LocalDate.of(2025, 3, 1);
    private static final LocalDate MARCH_2 = LocalDate.of(2025, 3, 2);
    private static final LocalDate MARCH_3 = LocalDate.of(2025, 3, 3);

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Без --from и --to обрабатываются все записи")
    void noFilterKeepsEverything() throws IOException, InterruptedException {
        assertThat(count(BOTH_DAYS, null, null)).isEqualTo(3000);
    }

    @Test
    @DisplayName("Только --from: открытая правая граница")
    void onlyFromIsOpenEnded() throws IOException, InterruptedException {
        assertThat(count(BOTH_DAYS, MARCH_1, null)).isEqualTo(3000);
        assertThat(count(BOTH_DAYS, MARCH_2, null)).isEqualTo(1500);
        assertThat(count(BOTH_DAYS, MARCH_3, null)).isZero();
    }

    @Test
    @DisplayName("Только --to: открытая левая граница")
    void onlyToIsOpenEnded() throws IOException, InterruptedException {
        assertThat(count(BOTH_DAYS, null, MARCH_1)).isEqualTo(1500);
        assertThat(count(BOTH_DAYS, null, MARCH_2)).isEqualTo(3000);
        assertThat(count(BOTH_DAYS, null, LocalDate.of(2025, 2, 28))).isZero();
    }

    @Test
    @DisplayName("Обе границы: период включительно")
    void bothBoundsAreInclusive() throws IOException, InterruptedException {
        assertThat(count(BOTH_DAYS, MARCH_1, MARCH_2)).isEqualTo(3000);
        assertThat(count(BOTH_DAYS, MARCH_2, MARCH_3)).isEqualTo(1500);
    }

    @Test
    @DisplayName("Границы дня: 00:00:00 первого дня входит, 00:00:00 после последнего дня нет")
    void boundaryTimesAreHandledExactly() throws IOException, InterruptedException {
        Path file = tempDir.resolve("boundaries.log");
        Files.write(
                file,
                List.of(
                        line("28/Feb/2025:23:59:59"),
                        line("01/Mar/2025:00:00:00"),
                        line("02/Mar/2025:23:59:59"),
                        line("03/Mar/2025:00:00:00")));

        assertThat(count(file.toString(), MARCH_1, MARCH_2)).isEqualTo(2);
    }

    private static long count(String source, LocalDate from, LocalDate to) throws IOException, InterruptedException {
        return LogParser.parse(InputSource.parse(source), from, to).totalRequests();
    }

    private static String line(String time) {
        return "1.2.3.4 - - [%s +0000] \"GET /x HTTP/1.1\" 200 10 \"-\" \"test\"".formatted(time);
    }
}
