package academy.incidentradar.report;

import academy.incidentradar.report.formatters.AdocFormatter;
import academy.incidentradar.report.formatters.JsonFormatter;
import academy.incidentradar.report.formatters.MdFormatter;
import academy.incidentradar.report.formatters.ReportHandler;
import academy.incidentradar.validation.UsageException;

public enum ReportFormat {
    JSON("json"),
    MARKDOWN("md"),
    ADOC("adoc");

    private final String extension;

    ReportFormat(String ext) {
        this.extension = ext;
    }

    public String getExtension() {
        return extension;
    }

    public static void checkFormat(String format) {
        format = format.trim().toLowerCase();
        int dotIndex = format.lastIndexOf(".");
        String ext = (dotIndex == -1) ? format : format.substring(dotIndex + 1);
        if (!"json".equals(ext) && !"md".equals(ext) && !"adoc".equals(ext)) {
            throw new UsageException("Неизвестный формат файла: " + ext);
        }
    }

    public static ReportHandler toRender(ReportFormat format) {
        return switch (format) {
            case JSON -> new JsonFormatter();
            case MARKDOWN -> new MdFormatter();
            case ADOC -> new AdocFormatter();
        };
    }
}
