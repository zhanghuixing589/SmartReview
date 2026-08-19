package org.example.smartreview.module.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * BailianEmbeddingClient
 * Calls Alibaba Bailian (Maas) embeddings API and returns embedding vectors.
 */
@Service
public class BailianEmbeddingClient {
    private final RestTemplate rest;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public BailianEmbeddingClient(ObjectMapper mapper,
                                  @Value("${smart-review.bailian.base-url}") String baseUrl,
                                  @Value("${smart-review.bailian.api-key:}") String apiKey,
                                  @Value("${smart-review.bailian.model:text-embedding-v4}") String model) {
        this.rest = new RestTemplate();
        this.mapper = mapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    public double[] embed(String text) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("bailian_api_key_missing");
        }
        String url = baseUrl;
        if (!url.endsWith("/v1/embeddings")) {
            url = url + "/v1/embeddings";
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);
        Map<String, Object> body = Map.of("model", model, "input", text);
        HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);
        ResponseEntity<String> resp = rest.exchange(url, HttpMethod.POST, req, String.class);
        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            throw new IllegalStateException("bailian_embed_failed:" + resp.getStatusCodeValue());
        }
        try {
            JsonNode root = mapper.readTree(resp.getBody());
            JsonNode embNode = root.path("data").path(0).path("embedding");
            if (!embNode.isArray()) {
                throw new IllegalStateException("invalid_bailian_response_embedding");
            }
            List<Double> list = new ArrayList<>();
            for (JsonNode n : embNode) {
                list.add(n.asDouble());
            }
            double[] arr = new double[list.size()];
            for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
            return arr;
        } catch (Exception e) {
            throw new IllegalStateException("parse_bailian_response_failed", e);
        }
    }
}
