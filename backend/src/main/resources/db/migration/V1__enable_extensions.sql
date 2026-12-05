-- pgvector powers similarity search for the RAG knowledge base (Phase 11).
-- gen_random_uuid() is built into PostgreSQL 13+, so no extra extension is needed for UUIDs.
CREATE EXTENSION IF NOT EXISTS vector;
