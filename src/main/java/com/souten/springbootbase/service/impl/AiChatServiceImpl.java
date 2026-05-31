package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.service.NativeVectorSearchService;
import com.souten.springbootbase.service.GoodsPriceMemoryService;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiChatMessageVO;
import com.souten.springbootbase.vo.response.AiChatSessionVO;
import com.souten.springbootbase.vo.response.AiFaqVO;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.util.HtmlUtils;

import jakarta.annotation.Resource;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    /** 上下文记忆：最近 N 条对话历史（user + assistant 各算一条） */
    private static final int HISTORY_MESSAGE_LIMIT = 10;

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

    @Resource
    private ChatModel chatModel;

    @Resource
    private NativeVectorSearchService nativeVectorSearchService;

    @Resource
    private GoodsPriceMemoryService goodsPriceMemoryService;

    @Override
    public void streamChat(Long userId, String sessionId, String message, com.souten.springbootbase.common.SseEmitterUTF8 emitter) {
        log.info("========== [ServiceImpl-streamChat] 入口 ==========");
        log.info("[ServiceImpl-入口] userId={} sessionId={} message='{}'", userId, sessionId, message);
        log.info("[ServiceImpl-入口] message长度={}字节(UTF-8) message字符数={}",
                message.getBytes(StandardCharsets.UTF_8).length, message.length());

        try {
            // ===== [L1] 会话处理 =====
            log.info("[ServiceImpl-L1] 开始会话处理...");
            boolean isNewSession = false;
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = UUID.randomUUID().toString().replace("-", "");
                isNewSession = true;
                log.info("[ServiceImpl-L1] 创建新会话: sessionId={}", sessionId);
                AiChatSession session = new AiChatSession();
                session.setSessionId(sessionId);
                session.setUserId(userId);
                String title = message.length() > 20 ? message.substring(0, 20) + "..." : message;
                session.setTitle(title);
                log.info("[ServiceImpl-L1] 新会话标题: '{}'", title);
                aiChatSessionMapper.insert(session);
                log.info("[ServiceImpl-L1] 新会话已存入DB: id={}", session.getId());
            } else {
                log.info("[ServiceImpl-L1] 使用已有会话: sessionId={}", sessionId);
                LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(AiChatSession::getSessionId, sessionId);
                AiChatSession session = aiChatSessionMapper.selectOne(queryWrapper);
                if (session != null) {
                    log.info("[ServiceImpl-L1] 找到已有会话: id={} title='{}'", session.getId(), session.getTitle());
                    LambdaUpdateWrapper<AiChatSession> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(AiChatSession::getId, session.getId())
                            .set(AiChatSession::getUpdateTime, java.time.LocalDateTime.now());
                    aiChatSessionMapper.update(null, updateWrapper);
                    log.info("[ServiceImpl-L1] 已更新会话updateTime");
                } else {
                    log.warn("[ServiceImpl-L1] sessionId={} 在数据库中不存在！", sessionId);
                }
            }

            // ===== [L1.5] 发送 sessionId 给前端 =====
            if (isNewSession) {
                try {
                    log.info("[ServiceImpl-SSE] 发送 sessionId 事件: data='{}'", sessionId);
                    emitter.send(SseEmitter.event().name("sessionId").data(sessionId));
                    log.info("[ServiceImpl-SSE] sessionId 事件发送成功");
                } catch (Exception e) {
                    log.error("[ServiceImpl-SSE] sessionId 事件发送失败: {}", e.getMessage(), e);
                }
            }

            // ===== [L2] 保存用户消息 =====
            log.info("[ServiceImpl-L2] 保存用户消息: role=user content长度={}", message.length());
            saveMessage(sessionId, "user", message);
            log.info("[ServiceImpl-L2] 用户消息已保存");

            final String finalSessionId = sessionId;
            final StringBuilder fullResponse = new StringBuilder();

            // ===== [L3] 向量检索 =====
            log.info("[ServiceImpl-L3] 开始向量检索...");
            long vectorStart = System.currentTimeMillis();
            List<String> context = nativeVectorSearchService.searchSimilar(message);
            long vectorEnd = System.currentTimeMillis();
            log.info("[ServiceImpl-L3] 向量检索完成，耗时={}ms，返回{}条结果", vectorEnd - vectorStart, context.size());
            if (context.isEmpty()) {
                log.warn("[ServiceImpl-L3] 向量检索未返回任何参考知识！用户问题: \"{}\"", message);
            }

            // ===== [L3.5] 判断是否命中高置信度 FAQ =====
            String faqDirectAnswer = nativeVectorSearchService.getDirectFaqAnswer(message);
            if (faqDirectAnswer != null && !faqDirectAnswer.isEmpty()) {
                log.info("[ServiceImpl-L3.5-FAQ直答] 命中高置信度FAQ，直接流式输出答案!");
                log.info("[ServiceImpl-L3.5-FAQ直答] 答案内容: {}", faqDirectAnswer);

                // 清洗脏数据
                faqDirectAnswer = cleanModelOutput(faqDirectAnswer);
                log.info("[ServiceImpl-L3.5-FAQ直答] 清洗后内容: {}", faqDirectAnswer);

                // 按整句/标点分块发送，模拟流式效果同时避免逐字符过慢
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("[^。！？，；]+[。！？，；]?");
                java.util.regex.Matcher matcher = pattern.matcher(faqDirectAnswer);
                while (matcher.find()) {
                    String chunk = matcher.group();
                    if (!chunk.isEmpty()) {
                        try {
                            emitter.send(SseEmitter.event().name("message").data(chunk));
                        } catch (Exception e) {
                            log.error("[ServiceImpl-L3.5-FAQ直答] SSE发送失败: {}", e.getMessage(), e);
                            return;
                        }
                    }
                }

                try {
                    log.info("[ServiceImpl-L3.5-FAQ直答] 发送 done 事件");
                    emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                } catch (Exception e) {
                    log.error("[ServiceImpl-L3.5-FAQ直答] done 事件发送失败: {}", e.getMessage(), e);
                }
                log.info("[ServiceImpl-L3.5-FAQ直答] 保存FAQ响应到DB: 长度={}", faqDirectAnswer.length());
                saveMessage(finalSessionId, "assistant", faqDirectAnswer);
                log.info("[ServiceImpl-L3.5-FAQ直答] FAQ响应已保存");
                try {
                    log.info("[ServiceImpl-L3.5-FAQ直答] 即将调用 emitter.complete()");
                    emitter.complete();
                    log.info("[ServiceImpl-L3.5-FAQ直答] emitter.complete() 调用成功");
                } catch (Exception e) {
                    log.error("[ServiceImpl-L3.5-FAQ直答] emitter.complete() 失败: {}", e.getMessage(), e);
                }
                return;
            } else {
                log.info("[ServiceImpl-L3.5] 未命中高置信度FAQ，将走LLM推理路径");
            }

            // ===== [L4] 构建双提示词 Prompt =====
            log.info("[ServiceImpl-L4] 开始构建双提示词 Prompt...");
            String systemPrompt = "你是订餐智能助手「小广」，友好、专业、接地气。\n\n回答规则：\n"
                    + "1. 必须严格根据下方【静态知识】中的内容回答，不要编造不存在的内容\n"
                    + "2. 涉及价格、优惠、菜品比较等，必须以【实时菜单数据】中的价格为准\n"
                    + "3. 如果【静态知识】中确实没有相关信息，才告知用户建议联系客服\n"
                    + "4. 回答简洁明了，不要遗漏用户问到的每一个问题";
            StringBuilder userMsg = new StringBuilder();
            // 第一段：向量检索结果（静态语义）
            userMsg.append("【静态知识】\n");
            if (!context.isEmpty()) {
                for (int i = 0; i < context.size(); i++) {
                    userMsg.append("【知识").append(i + 1).append("】").append(context.get(i)).append("\n");
                }
            } else {
                userMsg.append("（无匹配知识）\n");
            }
            // 第二段：JVM 实时数据（动态价格/状态）— 始终追加
            userMsg.append("\n【实时菜单数据（价格/状态以这部分为准）】\n");
            userMsg.append(goodsPriceMemoryService.buildPromptText());
            userMsg.append("\n用户问题：").append(message).append("\n请根据以上知识回答。");
            String userMessage = userMsg.toString();
            log.info("[ServiceImpl-L4] 双提示词Prompt构建完成，systemPrompt长度={}字符, userMessage长度={}字符", systemPrompt.length(), userMessage.length());

            // ===== [L5] LLM 调用 =====
            log.info("[ServiceImpl-L5] 开始创建 ChatClient 并调用 LLM...");
            ChatClient client = ChatClient.builder(chatModel).build();

            final AtomicBoolean emitterDead = new AtomicBoolean(false);
            final AtomicInteger chunkCount = new AtomicInteger(0);

            emitter.onCompletion(() -> {
                log.info("[ServiceImpl-emitter] onCompletion 回调触发");
                emitterDead.set(true);
            });
            emitter.onTimeout(() -> {
                log.warn("[ServiceImpl-emitter] onTimeout 回调触发! 120秒超时!");
                emitterDead.set(true);
            });
            emitter.onError((ex) -> {
                log.error("[ServiceImpl-emitter] onError 回调触发! error={}", ex.getMessage(), ex);
                emitterDead.set(true);
            });

            log.info("[ServiceImpl-L5] 即将调用 client.prompt().stream().content()...");
            long llmCallStart = System.currentTimeMillis();

            client.prompt()
                    .system(systemPrompt)
                    .user(userMessage)
                    .options(OpenAiChatOptions.builder()
                            .temperature(Double.valueOf(0.01))
                            .topP(Double.valueOf(0.1))
                            .build())
                    .stream()
                    .content()
                    .doOnNext(chunk -> {
                        if (emitterDead.get()) {
                            log.warn("[ServiceImpl-LLM-chunk] emitterDead=true，丢弃chunk");
                            return;
                        }
                        if (chunk != null && !chunk.isEmpty()) {
                            // 清洗脏数据
                            chunk = cleanModelOutput(chunk);
                            if (chunk.isEmpty()) return;

                            int idx = chunkCount.incrementAndGet();
                            fullResponse.append(chunk);
                            byte[] chunkBytes = chunk.getBytes(StandardCharsets.UTF_8);
                            log.info("[ServiceImpl-LLM-chunk#{}] 收到chunk: 字符数={} 字节数(UTF-8)={} 内容='{}'",
                                    idx, chunk.length(), chunkBytes.length, chunk.replaceAll("\n", "\\n"));
                            try {
                                emitter.send(SseEmitter.event().name("message").data(chunk));
                                log.info("[ServiceImpl-SSE-send] chunk#{} SSE发送成功", idx);
                            } catch (Exception e) {
                                log.error("[ServiceImpl-SSE-send] chunk#{} SSE发送失败: {}", idx, e.getMessage(), e);
                            }
                        }
                    })
                    .doOnComplete(() -> {
                        long llmCallEnd = System.currentTimeMillis();
                        log.info("[ServiceImpl-doOnComplete] LLM完成! 耗时={}ms chunk数={} 响应长度={}",
                                llmCallEnd - llmCallStart, chunkCount.get(), fullResponse.length());
                        if (emitterDead.get()) return;
                        if (fullResponse.length() == 0) {
                            try { emitter.send(SseEmitter.event().name("message").data("抱歉，AI 服务暂时不可用，请稍后再试。")); } catch (Exception ignored) {}
                        } else {
                            try { emitter.send(SseEmitter.event().name("done").data("[DONE]")); } catch (Exception e) { log.error("done事件发送失败", e); }
                            saveMessage(finalSessionId, "assistant", fullResponse.toString());
                        }
                        try { emitter.complete(); } catch (Exception e) { log.error("emitter.complete失败", e); }
                    })
                    .doOnError(e -> {
                        log.error("[ServiceImpl-doOnError] AI流式聊天异常! userId={} sessionId={} error={}",
                                userId, finalSessionId, e.getMessage(), e);
                        log.error("[ServiceImpl-doOnError] 异常类型: {}", e.getClass().getName());
                        log.error("[ServiceImpl-doOnError] 此时已收到{}个chunk fullResponse长度={}", chunkCount.get(), fullResponse.length());
                        if (emitterDead.get()) {
                            log.warn("[ServiceImpl-doOnError] emitterDead=true，不发送错误消息");
                            return;
                        }
                        try {
                            log.info("[ServiceImpl-doOnError] 发送错误提示给前端");
                            emitter.send(SseEmitter.event().data("抱歉，AI 服务暂时不可用，请稍后再试。"));
                            emitter.complete();
                            log.info("[ServiceImpl-doOnError] 错误提示发送成功，emitter已关闭");
                        } catch (Exception ex) {
                            log.error("[ServiceImpl-doOnError] 发送错误提示也失败了: {}", ex.getMessage(), ex);
                        }
                    })
                    .doOnCancel(() -> {
                        log.warn("[ServiceImpl-doOnCancel] 流被取消! 已收到{}个chunk fullResponse长度={}",
                                chunkCount.get(), fullResponse.length());
                    })
                    .subscribe();

            log.info("[ServiceImpl-L5] subscribe() 已提交，等待 LLM 响应...");

        } catch (Exception e) {
            log.error("[ServiceImpl-异常] AI聊天请求处理失败: userId={} sessionId={} message='{}'",
                    userId, sessionId, message, e);
            log.error("[ServiceImpl-异常] 异常类型: {} 异常消息: {}", e.getClass().getName(), e.getMessage());
            try {
                log.info("[ServiceImpl-异常] 发送异常提示给前端");
                emitter.send(SseEmitter.event().data("抱歉，AI 服务暂时不可用，请稍后再试。"));
                emitter.complete();
                log.info("[ServiceImpl-异常] 异常提示发送成功");
            } catch (Exception ex) {
                log.error("[ServiceImpl-异常] 发送异常提示失败: {}", ex.getMessage(), ex);
            }
        }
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
    @Transactional(rollbackFor = Exception.class)
    public void addFaq(AiFaqAddVO vo) {
        AiFaq faq = new AiFaq();
        faq.setQuestion(vo.getQuestion());
        faq.setAnswer(vo.getAnswer());
        faq.setCategory(vo.getCategory());
        faq.setSortOrder(vo.getSortOrder() != null ? vo.getSortOrder() : 0);
        faq.setStatus(vo.getStatus() != null ? vo.getStatus() : 1);
        aiFaqMapper.insert(faq);
        log.info("新增FAQ: question={}", vo.getQuestion());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editFaq(AiFaqEditVO vo) {
        AiFaq faq = aiFaqMapper.selectById(vo.getId());
        if (faq == null || faq.getDeleted() == 1) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        LambdaUpdateWrapper<AiFaq> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(AiFaq::getId, vo.getId());
        if (vo.getVersion() != null) {
            updateWrapper.eq(AiFaq::getVersion, vo.getVersion());
        }
        updateWrapper.set(AiFaq::getQuestion, vo.getQuestion());
        updateWrapper.set(AiFaq::getAnswer, vo.getAnswer());
        updateWrapper.set(AiFaq::getCategory, vo.getCategory());
        if (vo.getSortOrder() != null) {
            updateWrapper.set(AiFaq::getSortOrder, vo.getSortOrder());
        }
        if (vo.getStatus() != null) {
            updateWrapper.set(AiFaq::getStatus, vo.getStatus());
        }
        if (vo.getVersion() != null) {
            updateWrapper.set(AiFaq::getVersion, vo.getVersion() + 1);
        }
        int rows = aiFaqMapper.update(null, updateWrapper);
        if (rows == 0) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        log.info("编辑FAQ: id={}", vo.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFaq(Long id) {
        aiFaqMapper.deleteById(id);
        log.info("删除FAQ: id={}", id);
    }

    @Override
    public List<AiChatSessionVO> getSessionList(Long userId) {
        LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatSession::getUserId, userId);
        queryWrapper.eq(AiChatSession::getDeleted, 0);
        queryWrapper.orderByDesc(AiChatSession::getUpdateTime);

        List<AiChatSession> sessions = aiChatSessionMapper.selectList(queryWrapper);

        List<AiChatSessionVO> voList = sessions.stream().map(session -> {
            AiChatSessionVO vo = new AiChatSessionVO();
            org.springframework.beans.BeanUtils.copyProperties(session, vo);
            return vo;
        }).collect(Collectors.toList());
        return voList;
    }

    @Override
    public List<AiChatMessageVO> getSessionMessages(Long userId, String sessionId) {
        if (userId == null || userId == 0) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        LambdaQueryWrapper<AiChatSession> sessionQuery = new LambdaQueryWrapper<>();
        sessionQuery.eq(AiChatSession::getSessionId, sessionId);
        sessionQuery.eq(AiChatSession::getUserId, userId);
        sessionQuery.eq(AiChatSession::getDeleted, 0);
        AiChatSession session = aiChatSessionMapper.selectOne(sessionQuery);
        if (session == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        LambdaQueryWrapper<AiChatMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatMessage::getSessionId, sessionId);
        queryWrapper.eq(AiChatMessage::getDeleted, 0);
        queryWrapper.orderByAsc(AiChatMessage::getCreateTime);

        List<AiChatMessage> messages = aiChatMessageMapper.selectList(queryWrapper);

        List<AiChatMessageVO> voList = messages.stream().map(msg -> {
            AiChatMessageVO vo = new AiChatMessageVO();
            org.springframework.beans.BeanUtils.copyProperties(msg, vo);
            return vo;
        }).collect(Collectors.toList());
        return voList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSession(Long userId, String sessionId) {
        if (userId == null || userId == 0) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        LambdaQueryWrapper<AiChatSession> sessionQuery = new LambdaQueryWrapper<>();
        sessionQuery.eq(AiChatSession::getSessionId, sessionId);
        sessionQuery.eq(AiChatSession::getUserId, userId);
        AiChatSession session = aiChatSessionMapper.selectOne(sessionQuery);
        if (session == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        aiChatSessionMapper.deleteById(session.getId());

        LambdaQueryWrapper<AiChatMessage> msgQuery = new LambdaQueryWrapper<>();
        msgQuery.eq(AiChatMessage::getSessionId, sessionId);
        aiChatMessageMapper.delete(msgQuery);
    }

    @Override
    public void refreshKnowledgeBase() {
        goodsPriceMemoryService.refresh();
        log.info("[refreshKnowledgeBase] JVM 内存价格数据已刷新，当前{}条", goodsPriceMemoryService.getAll().size());
    }

    @Override
    public void streamChatWithOutputStream(Long userId, String sessionId, String message, java.io.OutputStream outputStream) {
        log.info("========== [streamChatWithOutputStream] 入口 ==========");
        log.info("[入口] userId={} sessionId={} message='{}'", userId, sessionId, message);

        try {
            // ===== [L1] 会话处理 =====
            boolean isNewSession = false;
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = UUID.randomUUID().toString().replace("-", "");
                isNewSession = true;
                log.info("[L1] 创建新会话: sessionId={}", sessionId);
                AiChatSession session = new AiChatSession();
                session.setSessionId(sessionId);
                session.setUserId(userId);
                String title = message.length() > 20 ? message.substring(0, 20) + "..." : message;
                session.setTitle(title);
                aiChatSessionMapper.insert(session);
            } else {
                LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(AiChatSession::getSessionId, sessionId);
                AiChatSession session = aiChatSessionMapper.selectOne(queryWrapper);
                if (session != null) {
                    LambdaUpdateWrapper<AiChatSession> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.eq(AiChatSession::getSessionId, sessionId)
                            .set(AiChatSession::getUpdateTime, java.time.LocalDateTime.now());
                    aiChatSessionMapper.update(null, updateWrapper);
                }
            }

            final String finalSessionId = sessionId;

            // 发送 sessionId 事件
            if (isNewSession) {
                writeSse(outputStream, "sessionId", sessionId);
            }

            // 保存用户消息
            saveMessage(finalSessionId, "user", message);

            // ===== [L3] 向量检索 =====
            List<String> context = nativeVectorSearchService.searchSimilar(message);
            log.info("[L3] 向量检索完成，返回{}条结果", context.size());

            // ===== [L3.5] 读取对话历史 =====
            String historyText = buildHistoryText(finalSessionId);
            log.info("[L3.5] 对话历史: {}字符 | 内容预览: {}", historyText.length(),
                    historyText.length() > 100 ? historyText.substring(0, 100) + "..." : historyText);

            // ===== [L4] 构建双提示词 Prompt =====
            String systemPrompt = "你是订餐智能助手「小广」，友好、专业、接地气。\n\n回答规则：\n"
                    + "1. 必须严格根据下方【静态知识】中的内容回答，不要编造不存在的内容\n"
                    + "2. 涉及价格、优惠、菜品比较等，必须以【实时菜单数据】中的价格为准\n"
                    + "3. 如果【静态知识】中确实没有相关信息，才告知用户建议联系客服\n"
                    + "4. 回答简洁明了，不要遗漏用户问到的每一个问题\n"
                    + "5. 参考【对话历史】理解用户意图，避免重复回答";
            StringBuilder userMsg = new StringBuilder();
            // 第零段：对话历史（让 LLM 知道之前聊了什么）
            userMsg.append("【对话历史】\n");
            if (!historyText.isEmpty()) {
                userMsg.append(historyText).append("\n");
            } else {
                userMsg.append("（无历史记录，这是新会话）\n");
            }
            // 第一段：向量检索结果（静态语义）
            userMsg.append("\n【静态知识】\n");
            if (!context.isEmpty()) {
                for (int i = 0; i < context.size(); i++) {
                    userMsg.append("【知识").append(i + 1).append("】").append(context.get(i)).append("\n");
                }
            } else {
                userMsg.append("（无匹配知识）\n");
            }
            // 第二段：JVM 实时数据（动态价格/状态）— 始终追加
            userMsg.append("\n【实时菜单数据（价格/状态以这部分为准）】\n");
            userMsg.append(goodsPriceMemoryService.buildPromptText());
            userMsg.append("\n用户问题：").append(message).append("\n请根据以上知识回答。");

            // ===== [L5] LLM 流式调用 =====
            // 使用阻塞队列实现跨线程安全写入 outputStream
            // 用 "__DONE__" 标记流结束，避免 CountDownLatch 超时问题
            final java.util.concurrent.LinkedBlockingQueue<String> chunkQueue = new java.util.concurrent.LinkedBlockingQueue<>();
            final StringBuilder fullResponse = new StringBuilder();
            final String DONE_MARKER = "__DONE__";

            ChatClient client = ChatClient.builder(chatModel).build();

            client.prompt()
                    .system(systemPrompt)
                    .user(userMsg.toString())
                    .options(OpenAiChatOptions.builder()
                            .temperature(Double.valueOf(0.01))
                            .topP(Double.valueOf(0.1))
                            .build())
                    .stream()
                    .content()
                    .doOnNext(chunk -> {
                        if (chunk != null && !chunk.isEmpty()) {
                            chunk = cleanModelOutput(chunk);
                            if (!chunk.isEmpty()) {
                                chunkQueue.offer(chunk);
                            }
                        }
                    })
                    .doOnComplete(() -> {
                        log.info("[doOnComplete] LLM完成! 响应长度={}", fullResponse.length());
                        chunkQueue.offer(DONE_MARKER);
                    })
                    .doOnError(e -> {
                        log.error("[doOnError] LLM异常: {}", e.getMessage(), e);
                        chunkQueue.offer(DONE_MARKER);
                    })
                    .subscribe();

            // 在当前线程中循环取出 chunk 并直接写入 outputStream（UTF-8 字节）
            // 使用 poll + 超时，避免 LLM 异常时无限阻塞
            long lastChunkTime = System.currentTimeMillis();
            while (true) {
                String chunk = chunkQueue.poll(10, java.util.concurrent.TimeUnit.SECONDS);
                if (chunk != null) {
                    lastChunkTime = System.currentTimeMillis();
                    if (DONE_MARKER.equals(chunk)) {
                        break;
                    }
                    fullResponse.append(chunk);
                    writeSse(outputStream, "message", chunk);
                } else if (System.currentTimeMillis() - lastChunkTime > 60_000) {
                    // 60秒无数据，超时退出
                    log.warn("[L5] LLM 60秒无数据，超时退出");
                    break;
                }
            }

            // 发送结束标记
            if (fullResponse.length() == 0) {
                writeSse(outputStream, "message", "抱歉，AI 服务暂时不可用，请稍后再试。");
            } else {
                writeSse(outputStream, "done", "[DONE]");
                saveMessage(finalSessionId, "assistant", fullResponse.toString());
            }
            outputStream.flush();

        } catch (Exception e) {
            log.error("[streamChatWithOutputStream] 异常: {}", e.getMessage(), e);
            try {
                writeSse(outputStream, "message", "抱歉，AI 服务暂时不可用，请稍后再试。");
                outputStream.flush();
            } catch (Exception ignored) {}
        }
    }

    /**
     * 直接写 UTF-8 字节到 OutputStream，完全控制编码。
     * 格式：event:<name>\ndata:<data>\n\n
     */
    private void writeSse(java.io.OutputStream os, String eventName, String data) {
        try {
            if (eventName != null && !eventName.isEmpty()) {
                os.write(("event:" + eventName + "\n").getBytes(StandardCharsets.UTF_8));
            }
            // 处理多行 data
            String[] lines = data.split("\n", -1);
            for (String line : lines) {
                os.write(("data:" + line + "\n").getBytes(StandardCharsets.UTF_8));
            }
            os.write("\n".getBytes(StandardCharsets.UTF_8));
            os.flush();
        } catch (Exception e) {
            log.warn("[writeSse] 写入失败: {}", e.getMessage());
        }
    }

    /**
     * 清洗模型输出中的脏数据：
     * 1. 去除不可见控制字符（保留换行、制表符）
     * 2. 去除模型可能泄露的角色标记（Assistant:、user:、pérdida 等）
     * 3. 去除乱码替换字符 U+FFFD
     */
    private String cleanModelOutput(String raw) {
        if (raw == null || raw.isEmpty()) return raw;
        String cleaned = raw
                // 去除 Unicode 控制字符（保留 \n \r \t）
                .replaceAll("[\\p{Cc}&&[^\\n\\r\\t]]", "")
                // 去除替换字符（U+FFFD，乱码时出现）
                .replace("�", "")
                // 去除模型可能输出的角色标记行
                .replaceAll("(?m)^(Assistant|assistant|USER|User|user)\\s*[:：].*", "")
                // 去除 pérdida 等错误标记
                .replaceAll("(?i)pérdida", "")
                .replaceAll("(?i)perdida", "")
                .trim();
        if (!cleaned.equals(raw)) {
            log.info("[cleanModelOutput] 清洗了脏数据: 原始长度={} 清洗后长度={}", raw.length(), cleaned.length());
        }
        return cleaned;
    }

    /**
     * 从 DB 读取最近 N 条对话历史，拼接为文本供 LLM 参考。
     * 格式：
     *   用户：xxx
     *   助手：xxx
     */
    private String buildHistoryText(String sessionId) {
        try {
            LambdaQueryWrapper<AiChatMessage> query = new LambdaQueryWrapper<>();
            query.eq(AiChatMessage::getSessionId, sessionId)
                 .eq(AiChatMessage::getDeleted, 0)
                 .orderByDesc(AiChatMessage::getCreateTime)
                 .last("LIMIT " + HISTORY_MESSAGE_LIMIT);
            List<AiChatMessage> messages = aiChatMessageMapper.selectList(query);
            if (messages.isEmpty()) return "";
            // 倒序恢复为正序
            Collections.reverse(messages);
            StringBuilder sb = new StringBuilder();
            for (AiChatMessage msg : messages) {
                String role = "assistant".equals(msg.getRole()) ? "助手" : "用户";
                String content = msg.getContent();
                // 解码 HTML 实体（saveMessage 时做了 htmlEscape）
                if (content != null) {
                    content = org.springframework.web.util.HtmlUtils.htmlUnescape(content);
                }
                sb.append(role).append("：").append(content).append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            log.warn("[buildHistoryText] 读取对话历史失败: {}", e.getMessage());
            return "";
        }
    }

    private void saveMessage(String sessionId, String role, String content) {
        AiChatMessage chatMessage = new AiChatMessage();
        chatMessage.setSessionId(sessionId);
        chatMessage.setRole(role);
        String escapedContent = HtmlUtils.htmlEscape(content);
        chatMessage.setContent(escapedContent);
        aiChatMessageMapper.insert(chatMessage);
    }
}