package academy.incidentradar.report.formatters;

import academy.incidentradar.report.Report;
import java.util.Map;

public final class AdocFormatter implements ReportHandler {

    @Override
    public String render(Report report) {
        StringBuilder adoc = new StringBuilder();

        adoc.append("= Статистика логов\n\n")
                .append("Всего запросов: ")
                .append(report.statistic().totalRequestsCount())
                .append("\n\nСредний размер ответа: ")
                .append(report.statistic().average())
                .append("\n\nМаксимальный размер ответа: ")
                .append(report.statistic().max())
                .append("\n\np95: ")
                .append(report.statistic().p95())
                .append("\n\n== Распределение кодов ответа\n\n");

        adoc.append("[cols=\"1,1\", options=\"header\"]\n").append("|===\n").append("| Код ответа | Количество\n");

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

        adoc.append("|===\n\n")
                .append("== Топ 10 ресурсов\n\n")
                .append("[cols=\"1,1\", options=\"header\"]\n")
                .append("|===\n")
                .append("| Ресурс | Количество запросов\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().topResources().entrySet()) {
            adoc.append("| ")
                    .append(entry.getKey())
                    .append("\n| ")
                    .append(entry.getValue())
                    .append("\n");
        }

        adoc.append("|===\n\n")
                .append("== Протоколы передачи данных\n\n")
                .append("[cols=\"1,1\", options=\"header\"]\n")
                .append("|===\n")
                .append("| Протокол | Количество запросов по протоколу\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().uniqueProtocols().entrySet()) {
            adoc.append("| ")
                    .append(entry.getKey())
                    .append("\n| ")
                    .append(entry.getValue())
                    .append("\n");
        }

        adoc.append("|===\n\n")
                .append("== Распределение запросов по дням недели\n\n")
                .append("[cols=\"1,1\", options=\"header\"]\n")
                .append("|===\n")
                .append("| День | Количество запросов\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().weekRequestDistribution().entrySet()) {
            adoc.append("| ")
                    .append(entry.getKey())
                    .append("\n| ")
                    .append(entry.getValue())
                    .append("\n");
        }

        adoc.append("|===\n\n").append("== Использованные файлы\n\n");

        for (String file : report.files()) {
            adoc.append("* ").append(file).append("\n");
        }

        return adoc.toString();
    }
}
