package com.souten.springbootbase.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 基于 pgvector 原生 SQL 的向量检索服务。
 * 直接在 goods / ai_faq / category 业务表上执行余弦相似度检索。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NativeVectorSearchService {

    private final EmbeddingModel embeddingModel;
    private final JdbcTemplate jdbcTemplate;

    /** 每次检索每张表取 topK 条 */
    private static final int TOP_K = 3;

    /**
     * 对用户问题进行向量检索，合并三张表的结果。
     * 按相似度降序排列，返回文本内容列表。
     */
    public List<String> searchSimilar(String question) {
        if (!StringUtils.hasText(question)) {
            return Collections.emptyList();
        }

        try {
            float[] queryEmbedding = embeddingModel.embed(question);
            String embeddingStr = toPgVectorString(queryEmbedding);

            List<SearchResult> allResults = new ArrayList<>();
            allResults.addAll(searchGoods(embeddingStr));
            allResults.addAll(searchFaq(embeddingStr));
            allResults.addAll(searchCategory(embeddingStr));

            allResults.sort((a, b) -> Double.compare(b.similarity, a.similarity));

            return allResults.stream()
                    .map(r -> r.content)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("[VectorSearch] 检索失败: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * 检索高置信度 FAQ 答案（相似度 > 0.85 直接返回答案）。
     */
    public String getDirectFaqAnswer(String question) {
        if (!StringUtils.hasText(question)) return null;

        try {
            float[] queryEmbedding = embeddingModel.embed(question);
            String embeddingStr = toPgVectorString(queryEmbedding);

            String sql = "SELECT answer, 1 - (embedding <=> ?::vector) AS similarity"
                    + " FROM ai_faq"
                    + " WHERE is_deleted = 0 AND status = 1 AND embedding IS NOT NULL"
                    + " ORDER BY embedding <=> ?::vector"
                    + " LIMIT 1";

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, embeddingStr, embeddingStr);
            if (rows.isEmpty()) return null;

            Map<String, Object> row = rows.get(0);
            double similarity = ((Number) row.get("similarity")).doubleValue();
            String answer = (String) row.get("answer");

            log.info("[VectorSearch] FAQ 最高相似度: {}", similarity);
            if (similarity > 0.70 && StringUtils.hasText(answer)) {
                return answer;
            }
            return null;
        } catch (Exception e) {
            log.warn("[VectorSearch] FAQ 直答检索失败: {}", e.getMessage());
            return null;
        }
    }

    private List<SearchResult> searchGoods(String embeddingStr) {
        String sql = "SELECT name, detail,"
                + " 1 - (embedding <=> ?::vector) AS similarity"
                + " FROM goods"
                + " WHERE deleted = 0 AND embedding IS NOT NULL"
                + " ORDER BY embedding <=> ?::vector"
                + " LIMIT ?";
        return executeSearch(sql, embeddingStr, embeddingStr, TOP_K);
    }

    private List<SearchResult> searchFaq(String embeddingStr) {
        String sql = "SELECT question, answer, category,"
                + " 1 - (embedding <=> ?::vector) AS similarity"
                + " FROM ai_faq"
                + " WHERE is_deleted = 0 AND status = 1 AND embedding IS NOT NULL"
                + " ORDER BY embedding <=> ?::vector"
                + " LIMIT ?";
        return executeSearch(sql, embeddingStr, embeddingStr, TOP_K);
    }

    private List<SearchResult> searchCategory(String embeddingStr) {
        String sql = "SELECT name, path,"
                + " 1 - (embedding <=> ?::vector) AS similarity"
                + " FROM category"
                + " WHERE deleted = 0 AND embedding IS NOT NULL"
                + " ORDER BY embedding <=> ?::vector"
                + " LIMIT ?";
        return executeSearch(sql, embeddingStr, embeddingStr, TOP_K);
    }

    private List<SearchResult> executeSearch(String sql, Object... params) {
        List<SearchResult> results = new ArrayList<>();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, params);
            for (Map<String, Object> row : rows) {
                double similarity = ((Number) row.get("similarity")).doubleValue();
                StringBuilder content = new StringBuilder();
                for (Map.Entry<String, Object> entry : row.entrySet()) {
                    if ("similarity".equals(entry.getKey())) continue;
                    if (entry.getValue() != null && StringUtils.hasText(entry.getValue().toString())) {
                        content.append(entry.getValue()).append(" ");
                    }
                }
                results.add(new SearchResult(content.toString().trim(), similarity));
            }
        } catch (Exception e) {
            log.warn("[VectorSearch] SQL 检索失败: {}", e.getMessage());
        }
        return results;
    }

    private String toPgVectorString(float[] embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(embedding[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    private static class SearchResult {
        final String content;
        final double similarity;

        SearchResult(String content, double similarity) {
            this.content = content;
            this.similarity = similarity;
        }
    }
}
