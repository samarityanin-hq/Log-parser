package academy.incidentradar.report.formatters;

import academy.incidentradar.report.Report;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class JsonFormatter implements ReportHandler {
    @Override
    public String render(Report report) throws JsonProcessingException {
        DefaultPrettyPrinter prettyPrinter = new DefaultPrettyPrinter();
        prettyPrinter.indentArraysWith(DefaultIndenter.SYSTEM_LINEFEED_INSTANCE);
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        mapper.setDefaultPrettyPrinter(prettyPrinter);

        ObjectNode json = mapper.createObjectNode();
        var files = json.putArray("files");
        for (String file : report.files()) {
            files.add(file);
        }
        json.put("totalRequestsCount", report.statistic().totalRequestsCount());

        ObjectNode responseSize = json.putObject("responseSizeInBytes");
        responseSize.put("average", report.statistic().average());
        responseSize.put("max", report.statistic().max());
        responseSize.put("p95", report.statistic().p95());

        json.set("resources", mapper.valueToTree(report.statistic().topResources()));
        json.set("responseCodes", mapper.valueToTree(report.statistic().codesDistribution()));
        json.set("protocols", mapper.valueToTree(report.statistic().uniqueProtocols()));
        json.set(
                "weekRequestDistribution", mapper.valueToTree(report.statistic().weekRequestDistribution()));

        return mapper.writeValueAsString(json);
    }
}
