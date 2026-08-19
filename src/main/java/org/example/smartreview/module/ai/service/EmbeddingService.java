package org.example.smartreview.module.ai.service;

import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {
    private final BailianEmbeddingClient bailian;

    public EmbeddingService(BailianEmbeddingClient bailian) {
        this.bailian = bailian;
    }

    public double[] embed(String text) {
        return bailian.embed(text);
    }
}
