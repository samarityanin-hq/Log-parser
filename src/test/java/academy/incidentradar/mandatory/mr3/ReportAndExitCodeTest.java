package academy.incidentradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import academy.incidentradar.support.CliRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: отчёты и коды возврата — blackbox-проверки CLI. */
@DisplayName("MR3. Отчёты и коды возврата")
class ReportAndExitCodeTest {

    private static final Path SAMPLES = Path.of("samples", "logs");
    private static final String FILE = "access-2025-03-01.log";
    private static final String REPORT_FILE = "report.md";

    @TempDir
    private Path tempDir;

    @Test
    @Disabled("MR3: реализуй тест и удали эту строку")
    @DisplayName("JSON-отчёт валиден и содержит все обязательные поля")
    void jsonReportIsValidAndComplete() {
        fail("Тест не реализован");
    }

    @Test
    @Disabled("MR3: реализуй тест и удали эту строку")
    @DisplayName("Markdown-отчёт содержит заголовок и таблицы")
    void markdownReportHasHeaderAndTables() {
        fail("Тест не реализован");
    }

    @Test
    @DisplayName("Существующий файл отчёта не перезаписывается -> ошибка")
    void existingOutputFileIsNotOverwritten() throws IOException {
        Files.writeString(tempDir.resolve(REPORT_FILE), "md content");
        var res = CliRunner.run(
                "-p", SAMPLES.resolve(FILE).toAbsolutePath().toString(), "-f", "markdown", "-o", REPORT_FILE);

        assertThat(res.exitCode()).isEqualTo(2);
    }

    @Test
    @DisplayName("Успешный запуск -> exit code 0")
    void successfulRunExitsWithZero() {
        var res = CliRunner.run("-p", SAMPLES.resolve(FILE).toAbsolutePath().toString(), "-f", "json");

        assertThat(res.exitCode()).isZero();
    }

    @Test
    @DisplayName("Некорректное использование -> exit code 2, а не 1")
    void misuseExitsWithTwoNotOne() {
        var res =
                CliRunner.run("-p", SAMPLES.resolve(FILE).toAbsolutePath().toString(), "-f", "json", "-o", "report.md");

        assertThat(res.exitCode()).isEqualTo(2);
        assertThat(res.stderr()).contains("Некорректное использование:");
    }
}
