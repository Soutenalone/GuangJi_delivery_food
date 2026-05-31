-- =====================================================
-- 数据清理脚本：清除 ai_faq 表中已逻辑删除的垃圾记录
-- 用途：清理历史遗留的 is_deleted=1 记录，保持数据库整洁
-- 警告：执行前请先确认！这些记录无法恢复！
-- =====================================================

-- 1. 先查看有多少条已逻辑删除的记录
SELECT id, question, category, status, is_deleted, create_time
FROM ai_faq
WHERE is_deleted = 1;

-- 2. 查看已逻辑删除的记录总数
SELECT COUNT(*) AS deleted_count
FROM ai_faq
WHERE is_deleted = 1;

-- 3. 执行清理（取消注释后执行）
-- DELETE FROM ai_faq WHERE is_deleted = 1;

-- 4. 清理完成后验证
-- SELECT COUNT(*) AS remaining_count FROM ai_faq;