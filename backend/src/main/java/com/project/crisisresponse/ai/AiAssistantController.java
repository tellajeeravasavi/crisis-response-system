package com.project.crisisresponse.ai;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Assistant & RAG", description = "Grounded disaster response answers using pgvector and system data")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class AiAssistantController {

    private final RagService ragService;

    public AiAssistantController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/query")
    @Operation(summary = "Ask the AI assistant a crisis response question grounded in disaster guidelines and system data")
    public RagDtos.QueryResponse query(@Valid @RequestBody RagDtos.QueryRequest request) {
        return ragService.query(request);
    }

    @PostMapping("/explain-plan/{planId}")
    @Operation(summary = "Get an AI-synthesized grounded explanation for a response plan")
    public RagDtos.QueryResponse explainPlan(@PathVariable UUID planId) {
        return ragService.explainPlanGrounded(planId);
    }
}
