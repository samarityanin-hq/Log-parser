package academy.incidentradar.parser;

import academy.incidentradar.readers.Reader;
import academy.incidentradar.source.InputSource;
import academy.incidentradar.statistics.IntermediateResult;
import academy.incidentradar.statistics.StatAccumulator;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collector;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Парсер логов
public final class LogParser {
    private static final Pattern PATTERN = Pattern.compile("^(?<ip>\\S+) \\S+ (?<user>\\S+) \\[(?<time>[^\\]]+)\\] "
            + "\"(?<method>\\S+) (?<resource>\\S+) (?<protocol>\\S+)\" "
            + "(?<status>\\d{3}) (?<bytes>\\d+) "
            + "\"(?<referer>[^\"]*)\" \"(?<agent>[^\"]*)\"$");

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    private static final Logger LOG = LoggerFactory.getLogger(LogParser.class);

    private LogParser() {}

    public static IntermediateResult parse(InputSource source, @Nullable LocalDate f, @Nullable LocalDate t)
            throws IOException, InterruptedException {

        try (Stream<LogRecord> logs = LogParser.toRecordStream(Reader.getStream(source))) {
            return logs.filter(FilterPredicate.timeFilter(f, t))
                    .collect(Collector.of(
                            StatAccumulator::new,
                            StatAccumulator::accept,
                            (l, r) -> { // заглушка обработки параллельного потока
                                throw new UnsupportedOperationException("Параллельная обработка не поддерживается");
                            },
                            StatAccumulator::toIntermediateResult));
        }
    }

    private static Stream<LogRecord> toRecordStream(Stream<String> lines) {
        return lines.map(LogParser::parseLine).flatMap(Optional::stream);
    }

    // проверка совпадения строки log.warn пишем если
    // 1 - строка не совпала, 2 - ошибка парсинга данных строки
    public static Optional<LogRecord> parseLine(String line) {
        Matcher matcher = PATTERN.matcher(line);
        if (!matcher.matches()) {
            LOG.warn("skipped malformed log line");
            return Optional.empty();
        }
        try {
            return Optional.of(toRecord(matcher));
        } catch (NumberFormatException | DateTimeParseException e) {
            LOG.warn("skipped malformed log line");
            return Optional.empty();
        }
    }

    private static LogRecord toRecord(Matcher matcher) throws NumberFormatException, DateTimeParseException {
        return new LogRecord(
                matcher.group("ip"),
                matcher.group("user"),
                parseDateTime(matcher.group("time")),
                matcher.group("method"),
                matcher.group("resource"),
                matcher.group("protocol"),
                Integer.parseInt(matcher.group("status")),
                Long.parseLong(matcher.group("bytes")),
                matcher.group("referer"),
                matcher.group("agent"));
    }

    private static LocalDateTime parseDateTime(String group) {
        return OffsetDateTime.parse(group, DATE_TIME_FORMATTER).toLocalDateTime();
    }
}
