package com.startup.ai.dto;

import com.startup.ai.entity.PromptType;
import java.util.List;

public record ChatResponse(
        Long conversationId,
        String reply,
        PromptType promptType,
        List<String> suggestedFollowUps
) {}
