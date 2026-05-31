package com.souten.springbootbase;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
@DisplayName("Embedding API 配置调试")
class EmbeddingConfigDebugTest {

    @Autowired
    private EmbeddingModel embeddingModel;
    
    @Value("${spring.ai.openai.base-url:}")
    private String baseUrl;
    
    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;
    
    @Value("${spring.ai.openai.embedding.options.model:}")
    private String embeddingModelName;

    @Test
    @DisplayName("打印 Embedding 配置信息")
    void printEmbeddingConfig() {
        System.out.println("========== Embedding 配置调试 ==========");
        System.out.println("Base URL: " + baseUrl);
        System.out.println("API Key (前10位): " + (apiKey.length() > 10 ? apiKey.substring(0, 10) + "..." : apiKey));
        System.out.println("Embedding Model: " + embeddingModelName);
        System.out.println("EmbeddingModel 类型: " + embeddingModel.getClass().getName());
        System.out.println("========================================");
    }
}
