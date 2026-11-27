package academy.incidentradar.report.formatters;

import academy.incidentradar.report.ComparisonReport;
import academy.incidentradar.statistics.LogStatistic;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

public final class ComparingReport {
    private static final String NO_DATA = "—";
    private static final double PERCENT = 100.0;
    private static final double EPSILON = 0.005;

    private ComparingReport() {}

    public static String render(ComparisonReport report) {
        LogStatistic a = report.first();
        LogStatistic b = report.second();
        StringBuilder md = new StringBuilder();

        md.append("# Сравнение периодов\n\n")
                .append("- **Период A (базовый):** ")
                .append(report.firstLabel())
                .append('\n')
                .append("- **Период B:** ")
                .append(report.secondLabel())
                .append("\n\n")
                .append("Изменение считается как B − A.\n\n");

        appendSummary(md, a, b);

        Set<Integer> codes = new TreeSet<>(a.codesDistribution().keySet());
        codes.addAll(b.codesDistribution().keySet());
        appendCountTable(
                md,
                "Коды ответа",
                "Код",
                codes,
                a.codesDistribution(),
                b.codesDistribution(),
                code -> code + " " + UtilFormatter.getStatusName(code));

        appendResources(md, a, b);

        Set<String> protocols = new TreeSet<>(a.uniqueProtocols().keySet());
        protocols.addAll(b.uniqueProtocols().keySet());
        appendCountTable(
                md, "Протоколы", "Протокол", protocols, a.uniqueProtocols(), b.uniqueProtocols(), Function.identity());

        // порядок дней берётся из карт: первой идёт карта периода A, недостающие дни добавляются из B
        Set<String> days = new LinkedHashSet<>(a.weekRequestDistribution().keySet());
        days.addAll(b.weekRequestDistribution().keySet());
        appendCountTable(
                md,
                "Распределение по дням недели",
                "День",
                days,
                a.weekRequestDistribution(),
                b.weekRequestDistribution(),
                Function.identity());

        appendFiles(md, report.files());
        return md.toString();
    }

    private static void appendSummary(StringBuilder md, LogStatistic a, LogStatistic b) {
        md.append("## Общие показатели\n\n");
        appendHeader(md, "Показатель");
        appendRow(md, "Всего запросов", a.totalRequestsCount(), b.totalRequestsCount());
        appendDecimalRow(md, "Средний размер ответа, байт", a.average(), b.average());
        appendRow(md, "Максимальный размер ответа, байт", a.max(), b.max());
        appendRow(md, "p95 размера ответа, байт", a.p95(), b.p95());
        md.append('\n');
    }

    private static <K> void appendCountTable(
            StringBuilder md,
            String title,
            String column,
            Collection<K> keys,
            Map<K, Integer> a,
            Map<K, Integer> b,
            Function<K, String> label) {
        md.append("## ").append(title).append("\n\n");
        if (keys.isEmpty()) {
            md.append("_Нет данных_\n\n");
            return;
        }
        appendHeader(md, column);
        for (K key : keys) {
            appendRow(md, label.apply(key), a.getOrDefault(key, 0), b.getOrDefault(key, 0));
        }
        md.append('\n');
    }

    private static void appendResources(StringBuilder md, LogStatistic a, LogStatistic b) {
        md.append("## Топ ресурсов\n\n");
        Set<String> union = new LinkedHashSet<>(a.topResources().keySet());
        union.addAll(b.topResources().keySet());
        if (union.isEmpty()) {
            md.append("_Нет данных_\n\n");
            return;
        }

        List<String> keys = new ArrayList<>(union);
        keys.sort(Comparator.comparingInt((String k) ->
                        -(a.topResources().getOrDefault(k, 0) + b.topResources().getOrDefault(k, 0)))
                .thenComparing(Comparator.naturalOrder()));

        appendHeader(md, "Ресурс");
        for (String key : keys) {
            Integer first = a.topResources().get(key);
            Integer second = b.topResources().get(key);

            String change = NO_DATA;
            String relative = NO_DATA;
            if (first != null && second != null) {
                change = delta(second - first);
                relative = percent(first, second);
            }

            md.append("| ")
                    .append(escape(key))
                    .append(" | ")
                    .append(first == null ? NO_DATA : String.valueOf(first))
                    .append(" | ")
                    .append(second == null ? NO_DATA : String.valueOf(second))
                    .append(" | ")
                    .append(change)
                    .append(" | ")
                    .append(relative)
                    .append(" |\n");
        }
        md.append("\n«—» означает, что ресурс не попал в топ-10 этого периода и точное число неизвестно.\n\n");
    }

    private static void appendFiles(StringBuilder md, List<String> files) {
        md.append("## Использованные файлы\n\n");
        for (String file : files) {
            md.append("- ").append(file).append('\n');
        }
    }

    private static void appendHeader(StringBuilder md, String firstColumn) {
        md.append("| ")
                .append(escape(firstColumn))
                .append(" | Период A | Период B | Изменение | Изменение, % |\n")
                .append("| :--- | ---: | ---: | ---: | ---: |\n");
    }

    private static void appendRow(StringBuilder md, String name, long a, long b) {
        md.append("| ")
                .append(escape(name))
                .append(" | ")
                .append(a)
                .append(" | ")
                .append(b)
                .append(" | ")
                .append(delta(b - a))
                .append(" | ")
                .append(percent((double) a, (double) b))
                .append(" |\n");
    }

    private static void appendDecimalRow(StringBuilder md, String name, double a, double b) {
        md.append("| ")
                .append(escape(name))
                .append(" | ")
                .append(decimal(a))
                .append(" | ")
                .append(decimal(b))
                .append(" | ")
                .append(deltaDecimal(b - a))
                .append(" | ")
                .append(percent(a, b))
                .append(" |\n");
    }

    private static String delta(long value) {
        return value == 0 ? "0" : String.format(Locale.ROOT, "%+d", value);
    }

    private static String deltaDecimal(double value) {
        return Math.abs(value) < EPSILON ? "0.00" : String.format(Locale.ROOT, "%+.2f", value);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String percent(double a, double b) {
        if (a == 0) {
            return b == 0 ? "0.00%" : NO_DATA;
        }
        double value = (b - a) / a * PERCENT;
        return Math.abs(value) < EPSILON ? "0.00%" : String.format(Locale.ROOT, "%+.2f%%", value);
    }

    private static String escape(String value) {
        return value.replace("|", "\\|");
    }
}
