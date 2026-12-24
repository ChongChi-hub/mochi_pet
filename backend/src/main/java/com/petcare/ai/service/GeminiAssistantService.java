package com.petcare.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.ai.config.GeminiProperties;
import com.petcare.ai.dto.AssistantActionLink;
import com.petcare.ai.dto.AssistantChatRequest;
import com.petcare.ai.dto.AssistantChatResponse;
import com.petcare.ai.dto.AssistantProductCard;
import com.petcare.ai.dto.AssistantStatusResponse;
import com.petcare.ai.dto.AssistantTurnRequest;
import com.petcare.ai.service.AiGroundingService.GroundingSnapshot;
import com.petcare.common.security.AuthPrincipal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Generates grounded Mochi Pet customer assistance via Google Gemini REST API with deterministic DB fallback.
 */
@Service
public class GeminiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAssistantService.class);

    private final GeminiProperties properties;
    private final AiGroundingService groundingService;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeminiAssistantService(
            GeminiProperties properties,
            AiGroundingService groundingService,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.groundingService = groundingService;
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public AssistantStatusResponse getStatus() {
        return new AssistantStatusResponse(properties.isConfigured(), properties.getModel());
    }

    public AssistantChatResponse chat(AssistantChatRequest request, AuthPrincipal principal) {
        GroundingSnapshot snapshot = groundingService.captureSnapshot(principal);
        List<AssistantActionLink> links = groundingService.suggestLinks(request.message(), snapshot);

        if (!properties.isConfigured()) {
            String fallback = groundingService.buildLocalFallbackReply(request.message(), snapshot);
            List<AssistantProductCard> cards = groundingService.suggestProductCards(request.message(), fallback, snapshot);
            return new AssistantChatResponse(fallback, "FALLBACK", "local-catalog-rag", links, cards);
        }

        try {
            String geminiReply = invokeGemini(request, groundingService.buildSystemInstruction(snapshot));
            if (geminiReply != null && !geminiReply.isBlank()) {
                String trimmed = geminiReply.trim();
                List<AssistantProductCard> cards = groundingService.suggestProductCards(request.message(), trimmed, snapshot);
                return new AssistantChatResponse(trimmed, "GEMINI", properties.getModel(), links, cards);
            }
        } catch (RestClientException ex) {
            log.warn("Gemini API call failed ({}); falling back to local grounded responder", ex.getMessage());
        } catch (Exception ex) {
            log.warn("Unexpected error parsing Gemini API response ({}); falling back", ex.getMessage());
        }

        String fallback = groundingService.buildLocalFallbackReply(request.message(), snapshot);
        List<AssistantProductCard> cards = groundingService.suggestProductCards(request.message(), fallback, snapshot);
        return new AssistantChatResponse(fallback, "FALLBACK", "local-catalog-rag", links, cards);
    }

    private String invokeGemini(AssistantChatRequest request, String systemInstruction) {
        String endpoint = normalizeBaseUrl(properties.getBaseUrl())
                + "/models/" + properties.getModel()
                + ":generateContent";

        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.history() != null) {
            int start = Math.max(0, request.history().size() - 8);
            for (int i = start; i < request.history().size(); i++) {
                AssistantTurnRequest turn = request.history().get(i);
                String geminiRole = "assistant".equalsIgnoreCase(turn.role())
                        || "model".equalsIgnoreCase(turn.role())
                        ? "model"
                        : "user";
                contents.add(Map.of(
                        "role", geminiRole,
                        "parts", List.of(Map.of("text", turn.content()))
                ));
            }
        }

        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", request.message()))
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("system_instruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
        ));
        payload.put("contents", contents);
        payload.put("generationConfig", Map.of(
                "temperature", 0.35,
                "maxOutputTokens", 700
        ));

        String rawResponse = restClient.post()
                .uri(endpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-goog-api-key", properties.getApiKey())
                .body(payload)
                .retrieve()
                .body(String.class);

        if (rawResponse == null || rawResponse.isBlank()) {
            return null;
        }

        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                return null;
            }
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                return null;
            }
            StringBuilder text = new StringBuilder();
            for (JsonNode part : parts) {
                String chunk = part.path("text").asText("");
                if (!chunk.isEmpty()) {
                    if (!text.isEmpty()) {
                        text.append('\n');
                    }
                    text.append(chunk);
                }
            }
            return text.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid Gemini JSON payload", ex);
        }
    }

    private static String normalizeBaseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return "https://generativelanguage.googleapis.com/v1beta";
        }
        return raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
    }
}
