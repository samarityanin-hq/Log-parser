package academy.incidentradar.parser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

public final class FilterPredicate {
    private FilterPredicate() {}

    public static Predicate<LogRecord> timeFilter(@Nullable LocalDate from, @Nullable LocalDate to) {
        Predicate<LogRecord> dateFilter = log -> true;

        if (from != null) {
            LocalDateTime start = from.atStartOfDay();
            dateFilter = dateFilter.and(log -> !log.timeLocal().isBefore(start));
        }

        if (to != null) {
            LocalDateTime end = to.plusDays(1).atStartOfDay();
            dateFilter = dateFilter.and(log -> log.timeLocal().isBefore(end));
        }

        return dateFilter;
    }
}
