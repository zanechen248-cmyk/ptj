package com.divination.mvp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class OpenAiResponsesClient {

    private static final Logger logger = LoggerFactory.getLogger(OpenAiResponsesClient.class);

    private final OpenAiProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiResponsesClient(OpenAiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public Optional<LlmDivinationPayload> generate(DivinationPrompt prompt, String requestApiKey) {
        if (!properties.enabled()) {
            return Optional.empty();
        }

        String effectiveApiKey = requestApiKey != null && !requestApiKey.isBlank()
                ? requestApiKey.trim()
                : properties.apiKey();

        if (effectiveApiKey.isBlank()) {
            return Optional.empty();
        }

        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", properties.model());
            requestBody.put("instructions", prompt.instructions());

            ArrayNode input = requestBody.putArray("input");
            input.addObject()
                    .put("role", "user")
                    .putArray("content")
                    .addObject()
                    .put("type", "input_text")
                    .put("text", prompt.userMessage());

            ObjectNode text = requestBody.putObject("text");
            ObjectNode format = text.putObject("format");
            format.put("type", "json_schema");
            format.put("name", "divination_result");
            format.put("strict", true);
            format.set("schema", buildSchema());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.baseUrl() + "/responses"))
                    .header("Authorization", "Bearer " + effectiveApiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                logger.warn("OpenAI API returned non-success status: {}", response.statusCode());
                return Optional.empty();
            }

            return extractPayload(response.body());
        } catch (InterruptedException exception) {
            logger.warn("OpenAI request was interrupted: {}", exception.getMessage());
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException exception) {
            logger.warn("OpenAI request failed: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    private ObjectNode buildSchema() {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");

        ObjectNode propertiesNode = schema.putObject("properties");
        propertiesNode.putObject("summary").put("type", "string");
        propertiesNode.putObject("interpretation").put("type", "string");

        ObjectNode signals = propertiesNode.putObject("signals");
        signals.put("type", "array");
        signals.putObject("items").put("type", "string");

        ObjectNode advice = propertiesNode.putObject("advice");
        advice.put("type", "array");
        advice.putObject("items").put("type", "string");

        propertiesNode.putObject("disclaimer").put("type", "string");

        ArrayNode required = schema.putArray("required");
        required.add("summary");
        required.add("interpretation");
        required.add("signals");
        required.add("advice");
        required.add("disclaimer");
        schema.put("additionalProperties", false);
        return schema;
    }

    private Optional<LlmDivinationPayload> extractPayload(String responseBody) throws IOException {
        JsonNode response = objectMapper.readTree(responseBody);
        JsonNode output = response.path("output");
        if (!output.isArray()) {
            return Optional.empty();
        }

        for (JsonNode item : output) {
            JsonNode content = item.path("content");
            if (!content.isArray()) {
                continue;
            }

            for (JsonNode contentItem : content) {
                if ("output_text".equals(contentItem.path("type").asText())) {
                    String text = contentItem.path("text").asText("");
                    if (!text.isBlank()) {
                        JsonNode payload = objectMapper.readTree(text);
                        return Optional.of(new LlmDivinationPayload(
                                payload.path("summary").asText(""),
                                payload.path("interpretation").asText(""),
                                toList(payload.path("signals")),
                                toList(payload.path("advice")),
                                payload.path("disclaimer").asText("")
                        ));
                    }
                }
            }
        }

        JsonNode outputText = response.path("output_text");
        if (outputText.isTextual() && !outputText.asText().isBlank()) {
            JsonNode payload = objectMapper.readTree(outputText.asText());
            return Optional.of(new LlmDivinationPayload(
                    payload.path("summary").asText(""),
                    payload.path("interpretation").asText(""),
                    toList(payload.path("signals")),
                    toList(payload.path("advice")),
                    payload.path("disclaimer").asText("")
            ));
        }

        return Optional.empty();
    }

    private List<String> toList(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isTextual()) {
                    values.add(item.asText());
                }
            }
        }
        return values;
    }
}
