package com.souten.springbootbase;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("local")
@DisplayName("硅基流动 API 连通性测试")
class SiliconFlowApiTest {

    @Autowired
    private EmbeddingModel embeddingModel;

    @Test
    @DisplayName("测试 Embedding API 连通性")
    void testEmbeddingApiConnectivity() {
        String testText = "如何下单？";
        float[] embedding = embeddingModel.embed(testText);
        
        assertNotNull(embedding, "Embedding 结果不应为 null");
        assertTrue(embedding.length > 0, "Embedding 结果不应为空");
        assertEquals(1024, embedding.length, "bge-m3 模型应该返回 1024 维向量");
        
        System.out.println("✅ Embedding API 连通性测试通过");
        System.out.println("向量维度: " + embedding.length);
        System.out.print("前10个值: ");
        for (int i = 0; i < 10 && i < embedding.length; i++) {
            System.out.print(embedding[i] + " ");
        }
        System.out.println();
    }

    @Test
    @DisplayName("测试 Embedding 语义相似度")
    void testEmbeddingSimilarity() {
        String text1 = "如何申请退款？";
        String text2 = "怎么退款？";
        String text3 = "今天天气怎么样？";
        
        float[] embedding1 = embeddingModel.embed(text1);
        float[] embedding2 = embeddingModel.embed(text2);
        float[] embedding3 = embeddingModel.embed(text3);
        
        double similarity12 = calculateCosineSimilarity(embedding1, embedding2);
        double similarity13 = calculateCosineSimilarity(embedding1, embedding3);
        
        System.out.println("✅ Embedding 语义相似度测试通过");
        System.out.println("「如何申请退款」vs「怎么退款」相似度: " + String.format("%.4f", similarity12));
        System.out.println("「如何申请退款」vs「今天天气」相似度: " + String.format("%.4f", similarity13));
        
        assertTrue(similarity12 > similarity13, "相似问题的相似度应该高于不相关问题");
    }

    private double calculateCosineSimilarity(float[] v1, float[] v2) {
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < v1.length; i++) {
            dotProduct += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
