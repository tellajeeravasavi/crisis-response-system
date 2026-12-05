package com.project.crisisresponse.ai;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RagDtos {

    private RagDtos() {
    }

    public record QueryRequest(
            @NotBlank String question,
            UUID incidentId,
            UUID planId
    ) {
    }

    public record SectionBreakdown(
            String retrievedKnowledge,
            String systemData,
            String modelExplanation
    ) {
    }

    public record Citation(
            UUID documentId,
            UUID chunkId,
            String documentTitle,
            int chunkIndex,
            double similarityScore
    ) {
    }

    public record QueryResponse(
            String answer,
            SectionBreakdown sections,
            List<Citation> citations,
            boolean grounded,
            String provider
    ) {
    }

    public record DocumentResponse(
            UUID id,
            String title,
            String sourceType,
            String category,
            String status,
            int chunkCount,
            Instant createdAt
    ) {
    }

    public record SearchRequest(
            @NotBlank String query,
            int limit
    ) {
    }

    public record SearchResultItem(
            UUID chunkId,
            UUID documentId,
            String documentTitle,
            int chunkIndex,
            String snippet,
            double score
    ) {
    }
}
