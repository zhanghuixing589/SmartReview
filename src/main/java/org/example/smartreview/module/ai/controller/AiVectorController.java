package org.example.smartreview.module.ai.controller;

import org.example.smartreview.module.ai.service.EmbeddingService;
import org.example.smartreview.module.ai.store.VectorStoreJdbc;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiVectorController {
    private final EmbeddingService embeddingService;
    private final VectorStoreJdbc store;

    public AiVectorController(EmbeddingService embeddingService, VectorStoreJdbc store) {
        this.embeddingService = embeddingService;
        this.store = store;
    }

    @PostMapping(value = "/ingest", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> ingest(@RequestBody Map<String, Object> body) {
        String text = (String) body.get("text");
        if (text == null || text.isBlank()) {
            return Map.of("status", "error", "message", "missing text");
        }
        String source = (String) body.getOrDefault("source", "inline");
        String docId = (String) body.getOrDefault("doc_id", "unknown");
        int chunkIdx = ((Number) body.getOrDefault("chunk_idx", 0)).intValue();
        String metadata = body.get("metadata") == null ? "{}" : body.get("metadata").toString();

        double[] emb = embeddingService.embed(text);
        // Ensure table with fixed dim 1024 (we use Flyway migration but double-check)
        store.ensureTable(emb.length);
        store.insert(source, docId, chunkIdx, text, metadata, emb);
        return Map.of("status", "ok", "dim", emb.length);
    }

    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, Object>> search(@RequestParam("q") String q, @RequestParam(value = "k", defaultValue = "5") int k) {
        double[] emb = embeddingService.embed(q);
        return store.search(emb, k);
    }
}
