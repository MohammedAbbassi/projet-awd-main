package com.startup.ai.dto;

import com.startup.ai.entity.PromptType;
import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
        Long conversationId,
        Long projectId,
        String userEmail,
        @NotBlank(message = "Le message ne peut pas être vide") String message,
        PromptType promptType
) {}
