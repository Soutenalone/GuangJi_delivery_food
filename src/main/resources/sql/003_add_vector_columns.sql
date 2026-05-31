-- =============================================
-- 003_add_vector_columns.sql
-- 为 goods / ai_faq / category 添加 pgvector 向量字段
-- 执行前提：PostgreSQL 已安装 pgvector 扩展
-- =============================================

-- 1. 确保 pgvector 扩展已安装（仅首次需要）
CREATE EXTENSION IF NOT EXISTS vector;

-- 2. goods 表：添加向量字段（bge-m3 输出维度 = 1024）
ALTER TABLE goods ADD COLUMN IF NOT EXISTS embedding vector(1024);

-- 3. ai_faq 表：添加向量字段
ALTER TABLE ai_faq ADD COLUMN IF NOT EXISTS embedding vector(1024);

-- 4. category 表：添加向量字段
ALTER TABLE category ADD COLUMN IF NOT EXISTS embedding vector(1024);

-- 5. 创建 hnsw 索引（余弦相似度，适合小数据量）
CREATE INDEX IF NOT EXISTS idx_goods_embedding
    ON goods USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

CREATE INDEX IF NOT EXISTS idx_faq_embedding
    ON ai_faq USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

CREATE INDEX IF NOT EXISTS idx_category_embedding
    ON category USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
