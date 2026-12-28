package com.startup.ai.dto;

import com.startup.ai.entity.PromptType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record GenerateRequest(
        @NotNull(message = "Task type is required") PromptType taskType,
        @NotBlank(message = "Topic is required") String topic,
        String targetCountry, // Tunisie, Maroc, Algerie
        String tone,          // Professionnel, Creatif, Vendeur
        Map<String, String> additionalContext
) {}
