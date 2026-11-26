package academy.incidentradar.report.formatters;

import academy.incidentradar.report.Report;
import com.fasterxml.jackson.core.JsonProcessingException;

public interface ReportHandler {
    String render(Report report) throws JsonProcessingException;
}
