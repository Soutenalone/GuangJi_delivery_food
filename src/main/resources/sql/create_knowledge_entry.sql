-- ============================================================
-- pgvector extension + knowledge_entry table
-- Database: shopping_platform
-- ============================================================

-- 1. 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 2. 创建 knowledge_entry 表
CREATE TABLE knowledge_entry (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type VARCHAR(20) NOT NULL,
    source_id   VARCHAR(64) NOT NULL,
    title       TEXT,
    content     TEXT NOT NULL,
    metadata    JSONB,
    enabled     BOOLEAN NOT NULL DEFAULT true,
    embedding   vector(1024) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. HNSW 向量索引 (cosine)
CREATE INDEX idx_knowledge_embedding
    ON knowledge_entry
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- 4. 业务索引
CREATE INDEX idx_knowledge_source ON knowledge_entry (source_type, source_id);
CREATE INDEX idx_knowledge_enabled ON knowledge_entry (enabled);

-- 5. 自动更新 updated_at 的触发器函数（如已存在则跳过）
CREATE OR REPLACE FUNCTION update_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 6. 绑定触发器
CREATE TRIGGER trg_knowledge_entry_update_time
    BEFORE UPDATE ON knowledge_entry
    FOR EACH ROW EXECUTE FUNCTION update_timestamp();
