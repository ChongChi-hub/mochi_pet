package com.petcare.ai.controller;

import com.petcare.ai.dto.AssistantChatRequest;
import com.petcare.ai.dto.AssistantChatResponse;
import com.petcare.ai.dto.AssistantStatusResponse;
import com.petcare.ai.service.GeminiAssistantService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public/personalized AI Assistant endpoints backed by Gemini + PostgreSQL RAG context.
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiAssistantController {

    private final GeminiAssistantService geminiAssistantService;

    public AiAssistantController(GeminiAssistantService geminiAssistantService) {
        this.geminiAssistantService = geminiAssistantService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<AssistantStatusResponse>> status() {
        return ResponseEntity.ok(ApiResponse.ok(geminiAssistantService.getStatus()));
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<AssistantChatResponse>> chat(
            @Valid @RequestBody AssistantChatRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(geminiAssistantService.chat(request, principal)));
    }
}
