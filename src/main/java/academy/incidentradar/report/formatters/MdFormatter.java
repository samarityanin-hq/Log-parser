package academy.incidentradar.report.formatters;

import academy.incidentradar.report.Report;
import java.util.Map;

public final class MdFormatter implements ReportHandler {
    @Override
    public String render(Report report) {
        StringBuilder markdown = new StringBuilder();

        markdown.append("# Статистика логов\n\n")
                .append("Всего запросов: ")
                .append(report.statistic().totalRequestsCount())
                .append("\n\nСредний размер ответа: ")
                .append(report.statistic().average())
                .append("\n\nМаксимальный размер ответа: ")
                .append(report.statistic().max())
                .append("\n\np95: ")
                .append(report.statistic().p95())
                .append("\n\n## Распределения кодов ответа")
                .append("\n\n| Код ответа | Количество |\n")
                .append("| :--- | :--- |\n");

        for (Map.Entry<Integer, Integer> entry :
                report.statistic().codesDistribution().entrySet()) {
            int code = entry.getKey();
            markdown.append(
                    String.format("| %d %s | %d |\n", code, UtilFormatter.getStatusName(code), entry.getValue()));
        }

        markdown.append("## Топ 10 ресурсов")
                .append("\n\n| Ресурс | Количество запросов |\n")
                .append("| :--- | :--- |\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().topResources().entrySet()) {
            markdown.append(String.format("| %s | %d |\n", entry.getKey(), entry.getValue()));
        }

        markdown.append("## Протоколы передачи данных")
                .append("\n\n| Протокол | Количество запросов по протоколу |\n")
                .append("| :--- | :--- |\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().uniqueProtocols().entrySet()) {
            markdown.append(String.format("| %s | %d |\n", entry.getKey(), entry.getValue()));
        }

        markdown.append("## Распределение запросов по дням недели")
                .append("\n\n| День | Количество запросов |\n")
                .append("| :--- | :--- |\n");

        for (Map.Entry<String, Integer> entry :
                report.statistic().weekRequestDistribution().entrySet()) {
            markdown.append(String.format("| %s | %d |\n", entry.getKey(), entry.getValue()));
        }

        markdown.append("\n ## Использованные файлы\n\n");

        for (String f : report.files()) {
            markdown.append(String.format("%s\n\n", f));
        }

        return markdown.toString();
    }
}
