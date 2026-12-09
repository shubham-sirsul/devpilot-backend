package com.devpilot.Backend.dtos;


import java.time.Instant;
import java.util.UUID;

import com.devpilot.Backend.Models.IndexStatus;

public record IndexStatusResponse(
        UUID repositoryId,
        IndexStatus indexStatus,
        int filesTotal,
        int filesProcessed,
        int chunkCount,
        Instant indexedAt,
        String errorMessage
) {
}