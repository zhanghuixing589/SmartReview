-- Flyway migration: create documents table with pgvector column (fixed dim 1024)

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS documents (
  id BIGSERIAL PRIMARY KEY,
  source VARCHAR(255),
  doc_id VARCHAR(255),
  chunk_idx INT,
  content TEXT,
  metadata JSONB,
  embedding VECTOR(1024)
);

CREATE INDEX IF NOT EXISTS idx_documents_embedding ON documents USING ivfflat(embedding vector_l2_ops) WITH (lists = 100);
