package com.souten.springbootbase.entity;

import lombok.Data;

/**
 * 知识库内容块（用于 RAG 向量化存储）
 */
@Data
public class KnowledgeChunk {
    
    /**
     * 知识类型：faq / goods / category
     */
    private String knowledgeType;
    
    /**
     * 原始数据表 ID
     */
    private Long originId;
    
    /**
     * 规整后的完整文本（向量化、LLM 上下文专用）
     */
    private String content;
    
    /**
     * 生成后的向量（1024 维 float 数组）
     */
    private float[] embedding;
}
