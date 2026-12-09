
package com.devpilot.Backend.Service.indexing;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EmbeddingBatcher {

    private final int maxBatchTokens;
    private final int maxBatchDocuments;

    public EmbeddingBatcher(
            @Value("${app.embedding.max-batch-tokens:5000}") int maxBatchTokens,
            @Value("${app.embedding.max-batch-documents:32}") int maxBatchDocuments) {

        if (maxBatchTokens <= 0 || maxBatchDocuments <= 0) {
            throw new IllegalArgumentException(
                    "Embedding batch limits must be positive");
        }

        this.maxBatchTokens = maxBatchTokens;
        this.maxBatchDocuments = maxBatchDocuments;
    }

    public int estimateBatchTokens(List<Document> documents) {
        return documents.stream()
                .mapToInt(document -> estimateTokens(document.getText()))
                .sum();
    }

    public List<List<Document>> createBatches(List<Document> documents) {

        List<List<Document>> batches = new ArrayList<>();
        List<Document> currentBatch = new ArrayList<>();

        int currentTokens = 0;

        for (Document document : documents) {

            int documentTokens = estimateTokens(document.getText());

            // Do not silently allow a single oversized document.
            if (documentTokens > maxBatchTokens) {
                throw new IllegalArgumentException(
                        "A document exceeds the configured embedding batch token limit");
            }

            if (!currentBatch.isEmpty() &&
                    (currentTokens + documentTokens > maxBatchTokens
                    || currentBatch.size() >= maxBatchDocuments)) {

                batches.add(currentBatch);
                currentBatch = new ArrayList<>();
                currentTokens = 0;
            }

            currentBatch.add(document);
            currentTokens += documentTokens;
        }

        if (!currentBatch.isEmpty()) {
            batches.add(currentBatch);
        }

        return batches;
    }

    private int estimateTokens(String text) {
        return Math.max(1, (text.length() + 3) / 4);
    }
}
