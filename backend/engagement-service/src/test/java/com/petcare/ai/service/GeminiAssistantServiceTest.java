package com.petcare.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.ai.config.GeminiProperties;
import com.petcare.ai.dto.AssistantChatRequest;
import com.petcare.ai.dto.AssistantChatResponse;
import com.petcare.ai.service.AiGroundingService.GroundingSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiAssistantServiceTest {

    @Test
    void chat_callsGeminiRestEndpointWhenConfiguredAndFallsBackOnError() {
        GeminiProperties props = new GeminiProperties();
        props.setEnabled(true);
        props.setApiKey("test-gemini-api-key");
        props.setModel("gemini-3.5-flash-lite");
        props.setBaseUrl("https://generativelanguage.googleapis.com/v1beta");

        AiGroundingService grounding = mock(AiGroundingService.class);
        GroundingSnapshot snapshot = new GroundingSnapshot(
                List.of(), List.of(), List.of(), List.of(),
                false, List.of(), List.of(), List.of()
        );
        when(grounding.captureSnapshot(any())).thenReturn(snapshot);
        when(grounding.buildSystemInstruction(snapshot)).thenReturn("SYSTEM PROMPT");
        when(grounding.suggestLinks(any(), any())).thenReturn(List.of());
        when(grounding.suggestProductCards(any(), any(), any())).thenReturn(List.of());
        when(grounding.buildLocalFallbackReply(any(), any())).thenReturn("Fallback reply from DB");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-gemini-api-key"))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  { "text": "Chào bạn! Bé có thể dùng hạt cá hồi Mochi." }
                                ]
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        GeminiAssistantService service = new GeminiAssistantService(props, grounding, builder, new ObjectMapper());
        AssistantChatResponse liveResponse = service.chat(new AssistantChatRequest("Tư vấn hạt cho bé", List.of()), null);
        assertThat(liveResponse.mode()).isEqualTo("GEMINI");
        assertThat(liveResponse.reply()).contains("hạt cá hồi Mochi");
        server.verify();

        // Next call fails upstream -> gracefully returns DB fallback instead of 500
        server.reset();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withServerError());

        AssistantChatResponse fallbackResponse = service.chat(new AssistantChatRequest("Tư vấn hạt", List.of()), null);
        assertThat(fallbackResponse.mode()).isEqualTo("FALLBACK");
        assertThat(fallbackResponse.reply()).isEqualTo("Fallback reply from DB");
        server.verify();
    }
}
