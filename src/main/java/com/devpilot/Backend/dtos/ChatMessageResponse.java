package com.devpilot.Backend.dtos;


import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.devpilot.Backend.Models.MessageRole;



public record ChatMessageResponse(
        UUID id,
        MessageRole role,
        String content,
        List<CitationDto> citations,
        Instant createdAt) {
}
