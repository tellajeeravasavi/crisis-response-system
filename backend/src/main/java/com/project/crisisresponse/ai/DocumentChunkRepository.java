package com.project.crisisresponse.ai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {

    List<DocumentChunk> findByDocumentIdOrderByChunkIndexAsc(UUID documentId);

    @Query(value = """
        SELECT c.* FROM document_chunks c
        WHERE lower(c.content) LIKE lower(concat('%', :keyword, '%'))
        LIMIT :limit
        """, nativeQuery = true)
    List<DocumentChunk> searchByKeyword(@Param("keyword") String keyword, @Param("limit") int limit);

    @Query(value = "SELECT * FROM document_chunks LIMIT :limit", nativeQuery = true)
    List<DocumentChunk> findTopChunks(@Param("limit") int limit);
}
