package org.example.smartreview.module.ai.store;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * VectorStoreJdbc using pgvector-java to bind vectors as PGvector objects.
 * This avoids SQL string concatenation and uses PreparedStatement.setObject for safety.
 */
@Repository
public class VectorStoreJdbc {
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public VectorStoreJdbc(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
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
        String sql = "INSERT INTO documents (source, doc_id, chunk_idx, content, metadata, embedding) VALUES (?, ?, ?, ?, ?::jsonb, ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, source);
            ps.setString(2, docId);
            ps.setInt(3, chunkIdx);
            ps.setString(4, content);
            ps.setString(5, metadataJson);
            // Use pgvector-java PGvector
            org.pgvector.PGvector vec = new org.pgvector.PGvector(embedding);
            ps.setObject(6, vec);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("failed to insert vector", e);
        }
    }

    public List<Map<String, Object>> search(double[] query, int k) {
        String sql = "SELECT id, source, doc_id, chunk_idx, content, metadata, embedding <-> ? AS distance FROM documents ORDER BY distance LIMIT ?";
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            org.pgvector.PGvector qvec = new org.pgvector.PGvector(query);
            ps.setObject(1, qvec);
            ps.setInt(2, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", rs.getLong("id"));
                    row.put("source", rs.getString("source"));
                    row.put("doc_id", rs.getString("doc_id"));
                    row.put("chunk_idx", rs.getInt("chunk_idx"));
                    row.put("content", rs.getString("content"));
                    row.put("metadata", rs.getString("metadata"));
                    row.put("distance", rs.getDouble("distance"));
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("vector search failed", e);
        }
        return result;
    }
}
