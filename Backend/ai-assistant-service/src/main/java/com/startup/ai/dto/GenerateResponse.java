package com.startup.ai.dto;

import com.startup.ai.entity.PromptType;
import java.util.List;

public record GenerateResponse(
        PromptType taskType,
        String topic,
        List<String> suggestions,
        String formattedOutput
) {}
