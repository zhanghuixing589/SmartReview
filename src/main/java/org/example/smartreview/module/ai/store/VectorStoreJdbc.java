package org.example.smartreview.module.ai.store;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;

@Repository
public class VectorStoreJdbc {
    private final JdbcTemplate jdbc;

    public VectorStoreJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void ensureTable(int dim) {
        jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector;");
        String sql = "CREATE TABLE IF NOT EXISTS documents (" +
                "id BIGSERIAL PRIMARY KEY," +
                "source VARCHAR(255)," +
                "doc_id VARCHAR(255)," +
                "chunk_idx INT," +
                "content TEXT," +
                "metadata JSONB," +
                "embedding VECTOR(" + dim + ")" +
                ");";
        jdbc.execute(sql);
        try {
            jdbc.execute("CREATE INDEX IF NOT EXISTS idx_documents_embedding ON documents USING ivfflat(embedding vector_l2_ops) WITH (lists = 100);");
        } catch (Exception ignored) {
            // index creation can fail if pgvector is not available; ignore to allow runtime
        }
    }

    public void insert(String source, String docId, int chunkIdx, String content, String metadataJson, double[] embedding) {
        String vectorLiteral = toVectorLiteral(embedding);
        String sql = "INSERT INTO documents (source, doc_id, chunk_idx, content, metadata, embedding) VALUES (?, ?, ?, ?, ?::jsonb, " + vectorLiteral + ")";
        jdbc.update(sql, source, docId, chunkIdx, content, metadataJson);
    }

    private String toVectorLiteral(double[] emb) {
        String s = DoubleStream.of(emb).mapToObj(Double::toString).collect(Collectors.joining(","));
        return "ARRAY[" + s + "]::vector";
    }

    public List<Map<String, Object>> search(double[] query, int k) {
        String qVec = toVectorLiteral(query);
        String sql = "SELECT id, source, doc_id, chunk_idx, content, metadata, embedding <-> " + qVec + " AS distance " +
                "FROM documents ORDER BY distance LIMIT ?";
        return jdbc.queryForList(sql, k);
    }
}
