package com.project.crisisresponse.ai;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
@Tag(name = "Knowledge Base", description = "Disaster guideline documents and vector similarity search")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class KnowledgeController {

    private final RagService ragService;

    public KnowledgeController(RagService ragService) {
        this.ragService = ragService;
    }

    @GetMapping("/documents")
    @Operation(summary = "List all indexed disaster guideline documents")
    public List<RagDtos.DocumentResponse> listDocuments() {
        return ragService.listDocuments();
    }

    @PostMapping("/search")
    @Operation(summary = "Search knowledge base chunks by semantic keywords and vector relevance")
    public List<RagDtos.SearchResultItem> search(@Valid @RequestBody RagDtos.SearchRequest request) {
        return ragService.search(request.query(), request.limit() > 0 ? request.limit() : 5);
    }
}
