package academy.incidentradar.report.formatters;

import academy.incidentradar.report.Report;
import java.util.Map;

public final class AdocFormatter implements ReportHandler {
    @Override
    public String render(Report report) {
        StringBuilder adoc = new StringBuilder();
        appendSummary(report, adoc);
        appendStatusSection(report, adoc);
        appendMapSection(
                adoc,
                "Топ 10 ресурсов",
                "Ресурс",
                "Количество запросов",
                report.statistic().topResources());
        appendMapSection(
                adoc,
                "Протоколы передачи данных",
                "Протокол",
                "Количество запросов по протоколу",
                report.statistic().uniqueProtocols());
        appendMapSection(
                adoc,
                "Распределение запросов по дням недели",
                "День",
                "Количество запросов",
                report.statistic().weekRequestDistribution());
        appendFilesSection(report, adoc);
        return adoc.toString();
    }

    private static void appendSummary(Report report, StringBuilder adoc) {
        adoc.append("= Статистика логов\n\n")
                .append("Всего запросов: ")
                .append(report.statistic().totalRequestsCount())
                .append("\n\nСредний размер ответа: ")
                .append(report.statistic().average())
                .append("\n\nМаксимальный размер ответа: ")
                .append(report.statistic().max())
                .append("\n\np95: ")
                .append(report.statistic().p95());
    }

    private static void appendStatusSection(Report report, StringBuilder adoc) {
        appendTableHeader(adoc, "Распределение кодов ответа", "Код ответа", "Количество");
        for (Map.Entry<Integer, Integer> entry :
                report.statistic().codesDistribution().entrySet()) {
            int code = entry.getKey();

            adoc.append("| ")
                    .append(code)
                    .append(" ")
                    .append(UtilFormatter.getStatusName(code))
                    .append("\n| ")
                    .append(entry.getValue())
                    .append("\n");
        }
        adoc.append("|===\n\n");
    }

    private static void appendMapSection(
            StringBuilder adoc, String title, String keyHeader, String valueHeader, Map<String, Integer> values) {
        appendTableHeader(adoc, title, keyHeader, valueHeader);
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            adoc.append("| ")
                    .append(entry.getKey())
                    .append("\n| ")
                    .append(entry.getValue())
                    .append("\n");
        }
        adoc.append("|===\n\n");
    }

    private static void appendFilesSection(Report report, StringBuilder adoc) {
        adoc.append("== Использованные файлы\n\n");
        for (String file : report.files()) {
            adoc.append("* ").append(file).append("\n");
        }
    }

    private static void appendTableHeader(StringBuilder adoc, String title, String keyHeader, String valueHeader) {
        adoc.append("== ")
                .append(title)
                .append("\n\n[cols=\"1,1\", options=\"header\"]\n|===\n| ")
                .append(keyHeader)
                .append(" | ")
                .append(valueHeader)
                .append("\n");
    }
}
