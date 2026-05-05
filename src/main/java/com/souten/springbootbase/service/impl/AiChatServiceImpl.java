package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiChatMessageVO;
import com.souten.springbootbase.vo.response.AiChatSessionVO;
import com.souten.springbootbase.vo.response.AiFaqVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 聊天 Service 实现
 * 使用内存关键词匹配 RAG（无需 embedding API）
 */
@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    @Resource
    private AiFaqMapper aiFaqMapper;

    @Resource
    private AiChatSessionMapper aiChatSessionMapper;

    @Resource
    private AiChatMessageMapper aiChatMessageMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private CategoryMapper categoryMapper;

    /** 内存知识库：存储所有文档文本 */
    private final List<KnowledgeDoc> knowledgeBase = new ArrayList<>();

    @PostConstruct
    public void init() {
        refreshKnowledgeBase();
    }

    @Override
    public Page<AiFaqVO> getFaqList(Integer pageNum, Integer pageSize, String category) {
        LambdaQueryWrapper<AiFaq> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiFaq::getDeleted, 0);
        if (StringUtils.hasText(category)) {
            queryWrapper.eq(AiFaq::getCategory, category);
        }
        queryWrapper.orderByAsc(AiFaq::getSortOrder);

        Page<AiFaq> faqPage = aiFaqMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<AiFaqVO> voList = faqPage.getRecords().stream().map(faq -> {
            AiFaqVO vo = new AiFaqVO();
            org.springframework.beans.BeanUtils.copyProperties(faq, vo);
            return vo;
        }).collect(Collectors.toList());

        Page<AiFaqVO> resultPage = new Page<>(pageNum, pageSize, faqPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public void addFaq(AiFaqAddVO vo) {
        AiFaq faq = new AiFaq();
        faq.setQuestion(vo.getQuestion());
        faq.setAnswer(vo.getAnswer());
        faq.setCategory(vo.getCategory());
        faq.setSortOrder(vo.getSortOrder() != null ? vo.getSortOrder() : 0);
        faq.setStatus(vo.getStatus() != null ? vo.getStatus() : 1);
        aiFaqMapper.insert(faq);
        log.info("新增FAQ: question={}", vo.getQuestion());
        refreshKnowledgeBase();
    }

    @Override
    public void editFaq(AiFaqEditVO vo) {
        AiFaq faq = aiFaqMapper.selectById(vo.getId());
        if (faq == null || faq.getDeleted() == 1) {
            throw new RuntimeException("FAQ不存在");
        }
        faq.setQuestion(vo.getQuestion());
        faq.setAnswer(vo.getAnswer());
        faq.setCategory(vo.getCategory());
        if (vo.getSortOrder() != null) {
            faq.setSortOrder(vo.getSortOrder());
        }
        if (vo.getStatus() != null) {
            faq.setStatus(vo.getStatus());
        }
        aiFaqMapper.updateById(faq);
        log.info("编辑FAQ: id={}", vo.getId());
        refreshKnowledgeBase();
    }

    @Override
    public void deleteFaq(Long id) {
        aiFaqMapper.deleteById(id);
        log.info("删除FAQ: id={}", id);
        refreshKnowledgeBase();
    }

    @Override
    public List<AiChatSessionVO> getSessionList(Long userId) {
        LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatSession::getUserId, userId);
        queryWrapper.eq(AiChatSession::getDeleted, 0);
        queryWrapper.orderByDesc(AiChatSession::getUpdateTime);

        return aiChatSessionMapper.selectList(queryWrapper).stream().map(session -> {
            AiChatSessionVO vo = new AiChatSessionVO();
            org.springframework.beans.BeanUtils.copyProperties(session, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<AiChatMessageVO> getSessionMessages(String sessionId) {
        LambdaQueryWrapper<AiChatMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatMessage::getSessionId, sessionId);
        queryWrapper.eq(AiChatMessage::getDeleted, 0);
        queryWrapper.orderByAsc(AiChatMessage::getCreateTime);

        return aiChatMessageMapper.selectList(queryWrapper).stream().map(msg -> {
            AiChatMessageVO vo = new AiChatMessageVO();
            org.springframework.beans.BeanUtils.copyProperties(msg, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void deleteSession(String sessionId) {
        LambdaQueryWrapper<AiChatSession> sessionQuery = new LambdaQueryWrapper<>();
        sessionQuery.eq(AiChatSession::getSessionId, sessionId);
        AiChatSession session = aiChatSessionMapper.selectOne(sessionQuery);
        if (session != null) {
            aiChatSessionMapper.deleteById(session.getId());
        }
        LambdaQueryWrapper<AiChatMessage> msgQuery = new LambdaQueryWrapper<>();
        msgQuery.eq(AiChatMessage::getSessionId, sessionId);
        aiChatMessageMapper.delete(msgQuery);
        log.info("删除会话: sessionId={}", sessionId);
    }

    @Override
    public void refreshKnowledgeBase() {
        log.info("开始刷新知识库...");
        try {
            List<KnowledgeDoc> docs = new ArrayList<>();

            // 1. 加载 FAQ 知识
            LambdaQueryWrapper<AiFaq> faqQuery = new LambdaQueryWrapper<>();
            faqQuery.eq(AiFaq::getDeleted, 0);
            faqQuery.eq(AiFaq::getStatus, 1);
            List<AiFaq> faqs = aiFaqMapper.selectList(faqQuery);
            for (AiFaq faq : faqs) {
                docs.add(new KnowledgeDoc(
                        "faq",
                        faq.getCategory() != null ? faq.getCategory() : "通用",
                        "Q: " + faq.getQuestion() + "\nA: " + faq.getAnswer()
                ));
            }

            // 2. 加载商品信息
            LambdaQueryWrapper<Goods> goodsQuery = new LambdaQueryWrapper<>();
            goodsQuery.eq(Goods::getStatus, 1);
            List<Goods> goodsList = goodsMapper.selectList(goodsQuery);

            List<Category> categories = categoryMapper.selectList(null);
            Map<Long, String> categoryNameMap = categories.stream()
                    .collect(Collectors.toMap(Category::getId, Category::getCategoryName));

            for (Goods goods : goodsList) {
                String content = String.format("菜品名称：%s\n分类：%s\n价格：%s元\n月销量：%s份\n描述：%s",
                        goods.getGoodsName(),
                        categoryNameMap.getOrDefault(goods.getCategoryId(), "其他"),
                        goods.getPrice() != null ? goods.getPrice().toString() : "0",
                        goods.getMonthlySales() != null ? goods.getMonthlySales().toString() : "0",
                        goods.getDescription() != null ? goods.getDescription() : "暂无描述");
                docs.add(new KnowledgeDoc("goods",
                        categoryNameMap.getOrDefault(goods.getCategoryId(), "其他"), content));
            }

            // 3. 加载分类信息
            for (Category category : categories) {
                docs.add(new KnowledgeDoc("category", "分类", "菜品分类：" + category.getCategoryName()));
            }

            // 4. 默认业务规则知识
            docs.add(new KnowledgeDoc("rule", "配送规则",
                    "配送规则：满50元免配送费，不满50元收取5元配送费。配送范围覆盖广州市区，预计30-45分钟送达。"));
            docs.add(new KnowledgeDoc("rule", "退换货",
                    "退换货政策：收到商品如有质量问题，请在30分钟内联系客服，我们将无条件退款或重新配送。食品类商品一经售出，非质量问题不支持退换。"));
            docs.add(new KnowledgeDoc("rule", "优惠活动",
                    "优惠活动：满100元减10元，满200元减25元。新用户首单立减5元。"));

            synchronized (knowledgeBase) {
                knowledgeBase.clear();
                knowledgeBase.addAll(docs);
            }
            log.info("知识库刷新完成，共 {} 条文档", docs.size());

        } catch (Exception e) {
            log.error("刷新知识库失败", e);
            throw new RuntimeException("刷新知识库失败: " + e.getMessage());
        }
    }

    /**
     * 根据用户问题搜索相关知识（关键词匹配）
     */
    public List<String> searchRelevantKnowledge(String query) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        // 分词：按常见标点和中英文分词
        String[] queryWords = query.toLowerCase()
                .split("[，。？！、\\s,?!.]+");

        synchronized (knowledgeBase) {
            // 计算每个文档的匹配分数
            List<Map.Entry<KnowledgeDoc, Integer>> scored = knowledgeBase.stream()
                    .map(doc -> {
                        String content = doc.content.toLowerCase();
                        int score = 0;
                        for (String word : queryWords) {
                            if (word.length() < 2) continue; // 忽略单字
                            if (content.contains(word)) {
                                score += 10;
                                // 标题/类型匹配加权
                                if (doc.type.toLowerCase().contains(word) ||
                                        doc.category.toLowerCase().contains(word)) {
                                    score += 5;
                                }
                            }
                        }
                        return Map.entry(doc, score);
                    })
                    .filter(e -> e.getValue() > 0)
                    .sorted((a, b) -> b.getValue() - a.getValue())
                    .limit(5)
                    .collect(Collectors.toList());

            return scored.stream()
                    .map(e -> e.getKey().content)
                    .collect(Collectors.toList());
        }
    }

    /**
     * 获取格式化后的知识库上下文（注入到 system prompt）
     */
    public String getKnowledgeContext(String query) {
        List<String> relevantDocs = searchRelevantKnowledge(query);
        if (relevantDocs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("\n\n=== 相关知识库内容 ===\n");
        for (int i = 0; i < relevantDocs.size(); i++) {
            sb.append("【").append(i + 1).append("】").append(relevantDocs.get(i)).append("\n");
        }
        sb.append("=== 知识库内容结束 ===\n");
        return sb.toString();
    }

    /** 内部知识文档结构 */
    private static class KnowledgeDoc {
        final String type;
        final String category;
        final String content;

        KnowledgeDoc(String type, String category, String content) {
            this.type = type;
            this.category = category;
            this.content = content;
        }
    }
}
