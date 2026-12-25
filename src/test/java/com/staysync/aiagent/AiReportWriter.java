package com.staysync.aiagent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Map;

public class AiReportWriter {

    private final ObjectMapper objectMapper;
    private final Path outputDir;

    public AiReportWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
        this.outputDir = Paths.get("target", "ai-agent-reports");
    }

    public void writeReport(AiAgentClient.AiAnalysisResult result) throws IOException {
        Files.createDirectories(outputDir);

        Path jsonFile = outputDir.resolve(result.testId() + ".json");
        objectMapper.writeValue(jsonFile.toFile(), result);

        Path mdFile = outputDir.resolve(result.testId() + ".md");
        Files.writeString(mdFile, toMarkdown(result));
    }

    private String toMarkdown(AiAgentClient.AiAnalysisResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(result.title()).append("\n\n");
        sb.append("- **Test ID**: `").append(result.testId()).append("`\n");
        sb.append("- **Provider Mode**: `").append(result.providerMode()).append("`\n");
        sb.append("- **Status**: **").append(result.status()).append("**\n");
        sb.append("- **Generated At**: ").append(LocalDateTime.now()).append("\n\n");

        sb.append("## Summary\n\n").append(result.summary()).append("\n\n");

        sb.append("## Findings\n\n");
        for (String finding : result.findings()) {
            sb.append("- ").append(finding).append("\n");
        }
        sb.append("\n");

        sb.append("## Recommendations\n\n");
        for (String rec : result.recommendations()) {
            sb.append("- ").append(rec).append("\n");
        }
        sb.append("\n");

        if (result.metrics() != null && !result.metrics().isEmpty()) {
            sb.append("## Metrics\n\n");
            for (Map.Entry<String, Object> entry : result.metrics().entrySet()) {
                sb.append("- **").append(entry.getKey()).append("**: ").append(entry.getValue()).append("\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
