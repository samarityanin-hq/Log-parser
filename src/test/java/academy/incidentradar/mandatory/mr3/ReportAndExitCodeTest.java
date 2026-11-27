package academy.incidentradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import academy.incidentradar.support.CliRunner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Обязательные тесты: отчёты и коды возврата, blackbox-проверки CLI. */
@DisplayName("MR3. Отчёты и коды возврата")
class ReportAndExitCodeTest {

    private static final Path SAMPLES = Path.of("samples", "logs");
    private static final String FILE = "access-2025-03-01.log";
    private static final String SECOND_FILE = "access-2025-03-02.log";
    private static final String REPORT_FILE = "report.md";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("JSON-отчёт валиден и содержит все обязательные поля")
    void jsonReportIsValidAndComplete() throws IOException {
        var res = CliRunner.run("-p", input(FILE), "-f", "json");

        assertThat(res.exitCode()).as("%s", res).isZero();
        // весь stdout должен быть одним JSON-документом: ничего лишнего рядом с отчётом
        JsonNode json = MAPPER.readTree(res.stdout());

        assertThat(json.has("files")).as("files").isTrue();
        assertThat(json.has("totalRequestsCount")).as("totalRequestsCount").isTrue();
        assertThat(json.has("resources")).as("resources").isTrue();
        assertThat(json.has("responseCodes")).as("responseCodes").isTrue();

        assertThat(json.path("files").isArray()).isTrue();
        assertThat(json.path("files").size()).isEqualTo(1);
        assertThat(json.path("files").get(0).asText()).endsWith(FILE);

        assertThat(json.path("totalRequestsCount").asLong()).isEqualTo(1500);

        JsonNode size = json.path("responseSizeInBytes");
        assertThat(size.path("average").asDouble()).isCloseTo(2385.76, within(0.01));
        assertThat(size.path("max").asLong()).isEqualTo(7734);
        assertThat(size.path("p95").asLong()).isEqualTo(5657);

        assertThat(json.path("resources").isContainerNode()).isTrue();
        assertThat(json.path("resources").size()).isBetween(1, 10);
        assertThat(json.path("responseCodes").isContainerNode()).isTrue();
        assertThat(json.path("responseCodes").size()).isPositive();
    }

    @Test
    @DisplayName("Markdown-отчёт содержит заголовок и таблицы")
    void markdownReportHasHeaderAndTables() {
        var res = CliRunner.run("-p", input(FILE), "-f", "markdown");

        assertThat(res.exitCode()).as("%s", res).isZero();
        String md = res.stdout();

        assertThat(md).startsWith("# ");
        assertThat(md.lines().filter(line -> line.startsWith("|")).count()).isGreaterThan(10);
        assertThat(md.lines().anyMatch(line -> line.matches("\\|[\\s:|-]+\\|")))
                .as("строка-разделитель таблицы")
                .isTrue();
        assertThat(md).contains("1500").contains("7734").contains("5657");
        assertThat(md).contains("200 OK").contains("/api/v1/accounts");
    }

    @Test
    @DisplayName("Бонус: AsciiDoc-отчёт содержит заголовок и таблицы")
    void adocReportHasHeaderAndTables() {
        var res = CliRunner.run("-p", input(FILE), "-f", "adoc");

        assertThat(res.exitCode()).as("%s", res).isZero();
        String adoc = res.stdout();

        assertThat(adoc).startsWith("= ");
        assertThat(adoc).contains("[cols").contains("|===");
        assertThat(adoc).contains("1500").contains("7734").contains("5657");
    }

    @ParameterizedTest(name = "Отчёт {0} записывается в {1}")
    @CsvSource({"json,report.json", "markdown,report.md", "adoc,report.adoc"})
    @DisplayName("Отчёт записывается в файл, а в stdout ничего не печатается")
    void reportIsWrittenToFile(String format, String fileName) throws IOException {
        var res = CliRunner.run(tempDir, null, "-p", input(FILE), "-f", format, "-o", fileName);

        assertThat(res.exitCode()).as("%s", res).isZero();
        assertThat(res.stdout()).isBlank();
        Path report = tempDir.resolve(fileName);
        assertThat(report).exists();
        assertThat(Files.readString(report)).isNotBlank().contains("1500");
    }

    @Test
    @DisplayName("JSON-файл отчёта содержит валидный JSON")
    void jsonFileIsValid() throws IOException {
        var res = CliRunner.run(tempDir, null, "-p", input(FILE), "-f", "json", "-o", "report.json");

        assertThat(res.exitCode()).as("%s", res).isZero();
        JsonNode json = MAPPER.readTree(Files.readString(tempDir.resolve("report.json")));
        assertThat(json.path("totalRequestsCount").asLong()).isEqualTo(1500);
    }

    @Test
    @DisplayName("Существующий файл отчёта не перезаписывается -> ошибка")
    void existingOutputFileIsNotOverwritten() throws IOException {
        Path existing = tempDir.resolve(REPORT_FILE);
        Files.writeString(existing, "md content");

        // рабочая директория процесса = tempDir, поэтому относительный -o указывает на созданный файл
        var res = CliRunner.run(tempDir, null, "-p", input(FILE), "-f", "markdown", "-o", REPORT_FILE);

        assertThat(res.exitCode()).as("%s", res).isEqualTo(2);
        assertThat(res.stderr()).isNotBlank();
        assertThat(Files.readString(existing)).isEqualTo("md content");
    }

    @Test
    @DisplayName("Успешный запуск -> exit code 0")
    void successfulRunExitsWithZero() {
        var res = CliRunner.run("-p", input(FILE), "-f", "json");

        assertThat(res.exitCode()).as("%s", res).isZero();
    }

    @Test
    @DisplayName("Некорректное использование -> exit code 2, а не 1")
    void misuseExitsWithTwoNotOne() {
        var res = CliRunner.run(tempDir, null, "-p", input(FILE), "-f", "json", "-o", "report.md");

        assertThat(res.exitCode()).as("%s", res).isEqualTo(2);
        assertThat(res.stderr()).contains("Некорректное использование:");
        assertThat(tempDir.resolve("report.md")).doesNotExist();
    }

    @Test
    @DisplayName("Ошибка при чтении данных не оставляет пустой файл отчёта")
    void failedRunDoesNotCreateReport() {
        var res = CliRunner.run(tempDir, null, "-p", "missing-file.log", "-f", "json", "-o", "report.json");

        assertThat(res.exitCode()).as("%s", res).isEqualTo(2);
        assertThat(tempDir.resolve("report.json")).doesNotExist();
    }

    @Test
    @DisplayName("Бонус: сравнение двух периодов выводит таблицы с разницей B - A")
    void comparisonOfTwoPeriodsShowsDifference() {
        // период A: 2025-03-01..2025-03-02 (3000 записей), период B: 2025-03-02..2025-03-03 (1500 записей)
        var res = CliRunner.run(
                "-p",
                input(FILE),
                input(SECOND_FILE),
                "--from",
                "2025-03-01",
                "--to",
                "2025-03-02",
                "--compare-from",
                "2025-03-02",
                "--compare-to",
                "2025-03-03");

        assertThat(res.exitCode()).as("%s", res).isZero();
        assertThat(res.stdout()).contains("# Сравнение периодов");
        assertThat(res.stdout().lines().toList()).contains("| Всего запросов | 3000 | 1500 | -1500 | -50.00% |");
        assertThat(res.stdout()).contains("| p95 размера ответа, байт | 5450 | 5255 |");
    }

    @Test
    @DisplayName("Бонус: границы второго периода проверяются как и основные -> exit code 2")
    void invalidComparisonBordersExitWithTwo() {
        var res = CliRunner.run("-p", input(FILE), "--compare-from", "2025-03-05", "--compare-to", "2025-03-01");

        assertThat(res.exitCode()).as("%s", res).isEqualTo(2);
        assertThat(res.stderr()).isNotBlank();
    }

    private static String input(String fileName) {
        return SAMPLES.resolve(fileName).toAbsolutePath().toString();
    }
}
