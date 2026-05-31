package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.AiFaqMapper;
import com.souten.springbootbase.mapper.CategoryMapper;
import com.souten.springbootbase.mapper.GoodsMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class VectorSyncService {

    private final GoodsMapper goodsMapper;
    private final CategoryMapper categoryMapper;
    private final AiFaqMapper aiFaqMapper;
    private final EmbeddingModel embeddingModel;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 更新 goods + category 表的向量。
     * 向量内容：名称 + 描述 + 分类（不含价格/状态）。
     */
    public void syncGoodsAndCategory() {
        log.info("[VectorSync] 开始同步 goods + category 向量...");
        syncGoodsEmbeddings();
        syncCategoryEmbeddings();
        log.info("[VectorSync] goods + category 向量同步完成");
    }

    /**
     * 仅更新 ai_faq 表的向量。
     * 向量内容：问题 + 答案。
     */
    public void syncFaq() {
        log.info("[VectorSync] 开始同步 FAQ 向量...");
        syncFaqEmbeddings();
        log.info("[VectorSync] FAQ 向量同步完成");
    }

    private void syncGoodsEmbeddings() {
        LambdaQueryWrapper<Goods> query = new LambdaQueryWrapper<>();
        query.eq(Goods::getDeleted, 0);
        List<Goods> goodsList = goodsMapper.selectList(query);

        if (goodsList.isEmpty()) {
            log.info("[VectorSync] goods 同步：无数据，跳过");
            return;
        }

        Map<Long, String> catMap = loadCategoryMap();

        // 全量构建文本（不管原来有没有向量，全部重新生成）
        List<String> texts = new ArrayList<>(goodsList.size());
        for (Goods goods : goodsList) {
            texts.add(buildGoodsVectorText(goods, catMap));
        }

        // 一次批量调用 embedding 模型
        log.info("[VectorSync] goods 全量批量向量化：{}条，开始调用 embedding 模型...", texts.size());
        long start = System.currentTimeMillis();
        List<float[]> embeddings = embeddingModel.embed(texts);
        log.info("[VectorSync] goods 全量批量向量化完成，耗时={}ms", System.currentTimeMillis() - start);

        // 全量写回数据库
        int updateCount = 0;
        int failCount = 0;
        for (int i = 0; i < goodsList.size(); i++) {
            try {
                String text = texts.get(i);
                if (!StringUtils.hasText(text.trim())) {
                    continue;
                }
                float[] embedding = embeddings.get(i);
                if (embedding == null || embedding.length == 0) {
                    failCount++;
                    continue;
                }
                String embeddingStr = toPgVectorString(embedding);
                jdbcTemplate.update(
                        "UPDATE goods SET embedding = ?::vector WHERE id = ?",
                        embeddingStr, goodsList.get(i).getId());
                updateCount++;
            } catch (Exception e) {
                log.warn("[VectorSync] goods id={} 向量写回失败: {}", goodsList.get(i).getId(), e.getMessage());
                failCount++;
            }
        }
        log.info("[VectorSync] goods 全量同步完成：总{}条，成功{}条，失败{}条",
                goodsList.size(), updateCount, failCount);
    }

    private String buildGoodsVectorText(Goods goods, Map<Long, String> catMap) {
        StringBuilder sb = new StringBuilder();
        sb.append("菜品名称：").append(goods.getName());
        if (StringUtils.hasText(goods.getDetail())) {
            sb.append("\n描述：").append(goods.getDetail());
        }
        String catName = catMap.get(goods.getCategoryId());
        if (StringUtils.hasText(catName)) {
            sb.append("\n分类：").append(catName);
        }
        return sb.toString();
    }

    private void syncCategoryEmbeddings() {
        LambdaQueryWrapper<Category> query = new LambdaQueryWrapper<>();
        query.eq(Category::getDeleted, 0);
        List<Category> categories = categoryMapper.selectList(query);

        if (categories.isEmpty()) {
            log.info("[VectorSync] category 同步：无数据，跳过");
            return;
        }

        // 全量构建文本
        List<String> texts = new ArrayList<>(categories.size());
        for (Category cat : categories) {
            String text = "分类名称：" + cat.getName();
            if (StringUtils.hasText(cat.getPath())) {
                text += "\n分类路径：" + cat.getPath();
            }
            texts.add(text);
        }

        // 一次批量调用 embedding 模型
        log.info("[VectorSync] category 全量批量向量化：{}条，开始调用 embedding 模型...", texts.size());
        long start = System.currentTimeMillis();
        List<float[]> embeddings = embeddingModel.embed(texts);
        log.info("[VectorSync] category 全量批量向量化完成，耗时={}ms", System.currentTimeMillis() - start);

        // 全量写回数据库
        int updateCount = 0;
        int failCount = 0;
        for (int i = 0; i < categories.size(); i++) {
            try {
                float[] embedding = embeddings.get(i);
                if (embedding == null || embedding.length == 0) {
                    failCount++;
                    continue;
                }
                String embeddingStr = toPgVectorString(embedding);
                jdbcTemplate.update(
                        "UPDATE category SET embedding = ?::vector WHERE id = ?",
                        embeddingStr, categories.get(i).getId());
                updateCount++;
            } catch (Exception e) {
                log.warn("[VectorSync] category id={} 向量写回失败: {}", categories.get(i).getId(), e.getMessage());
                failCount++;
            }
        }
        log.info("[VectorSync] category 全量同步完成：总{}条，成功{}条，失败{}条",
                categories.size(), updateCount, failCount);
    }

    private void syncFaqEmbeddings() {
        LambdaQueryWrapper<AiFaq> query = new LambdaQueryWrapper<>();
        query.eq(AiFaq::getDeleted, 0).eq(AiFaq::getStatus, 1);
        List<AiFaq> faqs = aiFaqMapper.selectList(query);

        if (faqs.isEmpty()) {
            log.info("[VectorSync] FAQ 同步：无数据，跳过");
            return;
        }

        // 全量构建文本（不管原来有没有向量，全部重新生成）
        List<String> texts = new ArrayList<>(faqs.size());
        for (AiFaq faq : faqs) {
            String text = "Q: " + faq.getQuestion() + "\nA: " + faq.getAnswer();
            if (StringUtils.hasText(faq.getCategory())) {
                text += "\n分类：" + faq.getCategory();
            }
            texts.add(text);
        }

        // 一次批量调用 embedding 模型
        log.info("[VectorSync] FAQ 全量批量向量化：{}条，开始调用 embedding 模型...", texts.size());
        long start = System.currentTimeMillis();
        List<float[]> embeddings = embeddingModel.embed(texts);
        log.info("[VectorSync] FAQ 全量批量向量化完成，耗时={}ms", System.currentTimeMillis() - start);

        // 全量写回数据库
        int updateCount = 0;
        int failCount = 0;
        for (int i = 0; i < faqs.size(); i++) {
            try {
                float[] embedding = embeddings.get(i);
                if (embedding == null || embedding.length == 0) {
                    failCount++;
                    continue;
                }
                String embeddingStr = toPgVectorString(embedding);
                jdbcTemplate.update(
                        "UPDATE ai_faq SET embedding = ?::vector WHERE id = ?",
                        embeddingStr, faqs.get(i).getId());
                updateCount++;
            } catch (Exception e) {
                log.warn("[VectorSync] faq id={} 向量写回失败: {}", faqs.get(i).getId(), e.getMessage());
                failCount++;
            }
        }
        log.info("[VectorSync] FAQ 全量同步完成：总{}条，成功{}条，失败{}条",
                faqs.size(), updateCount, failCount);
    }

    private Map<Long, String> loadCategoryMap() {
        LambdaQueryWrapper<Category> catQuery = new LambdaQueryWrapper<>();
        catQuery.eq(Category::getDeleted, 0);
        List<Category> categories = categoryMapper.selectList(catQuery);
        Map<Long, String> map = new HashMap<>();
        for (Category c : categories) {
            map.put(c.getId(), c.getName());
        }
        return map;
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
}
