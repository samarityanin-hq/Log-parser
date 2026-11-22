package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.parser.LogParser;
import academy.incidentradar.parser.LogRecord;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.support.CliRunner;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты: разбор строки лога. */
@DisplayName("MR2. Парсер строки лога")
class LogParsingTest {
    private static final String WARNING = "skipped malformed log line";
    private static final Path MALFORMED_LOG =
            Path.of("samples", "logs", "malformed.log").toAbsolutePath();

    private static final String REFERENCE_LINE = "93.180.71.3 - - [17/May/2015:08:05:32 +0000] "
            + "\"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"";

    private static final String SAMPLE_LINE = "80.91.33.133 - petrova [01/Mar/2025:00:00:33 +0000] "
            + "\"POST /api/v1/payments HTTP/1.1\" 404 3073 \"https://example.org/\" \"curl/8.7.1\"";

    @Test
    @DisplayName("Эталонная строка разбирается на корректные поля")
    void referenceLineIsParsedCorrectly() {
        LogRecord record = LogParser.parseLine(REFERENCE_LINE).orElseThrow();

        assertThat(record)
                .isEqualTo(new LogRecord(
                        "93.180.71.3",
                        "-",
                        LocalDateTime.of(2015, 5, 17, 8, 5, 32),
                        "GET",
                        "/downloads/product_1",
                        "HTTP/1.1",
                        304,
                        0,
                        "-",
                        "Debian APT-HTTP/1.3"));
    }

    @Test
    @DisplayName("Метод, ресурс и протокол разбираются в три отдельных поля")
    void requestIsSplitIntoThreeFields() {
        LogRecord record = LogParser.parseLine(SAMPLE_LINE).orElseThrow();

        assertThat(record.method()).isEqualTo("POST");
        assertThat(record.resource()).isEqualTo("/api/v1/payments");
        assertThat(record.protocol()).isEqualTo("HTTP/1.1");
        assertThat(record.status()).isEqualTo(404);
        assertThat(record.bodyBytesSent()).isEqualTo(3073L);
        assertThat(record.remoteUser()).isEqualTo("petrova");
    }

    @ParameterizedTest(name = "Битая строка [{0}] пропускается")
    @ValueSource(
            strings = {
                "",
                "это вообще не лог",
                "93.180.71.3 - - [НЕ-ДАТА] \"GET /api/v1/cards HTTP/1.1\" 200 512 \"-\" \"curl/8.7.1\"",
                "93.180.71.3 - - [01/Mar/2025:12:00:00 +0000] \"GET /api/v1/cards HTTP/1.1\" двести 512 \"-\" \"curl\"",
                "- - - [01/Mar/2025:12:00:00 +0000] \"\" 200 0 \"-\" \"-\"",
                "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\""
            })
    @DisplayName("Битая строка даёт пустой результат, а не исключение")
    void malformedLineIsEmpty(String line) {
        Optional<LogRecord> result = LogParser.parseLine(line);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Битая строка пропускается с warning'ом, программа не падает")
    void malformedLineIsSkippedWithWarning() throws Exception {
        long validRecords = LogParser.parse(InputSource.parse(MALFORMED_LOG.toString()), null, null)
                .totalRequests();
        var result = CliRunner.run("-p", MALFORMED_LOG.toString());

        long warnings =
                result.stderr().lines().filter(line -> line.contains(WARNING)).count();

        assertThat(result.exitCode()).as("%s", result).isZero();
        assertThat(validRecords).isEqualTo(7);
        assertThat(warnings).isEqualTo(6);
    }
}
