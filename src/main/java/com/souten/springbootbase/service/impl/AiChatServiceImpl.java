package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.*;
import com.souten.springbootbase.mapper.*;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.service.AiChatTools;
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
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.DefaultToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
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
import java.util.stream.Collectors;

@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    /** 上下文记忆：最近 N 条对话历史（user + assistant 各算一条） */
    private static final int HISTORY_MESSAGE_LIMIT = 10;

    /** 工具调用最大轮次，防止无限循环 */
    private static final int MAX_TOOL_ROUND = 3;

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
    @Qualifier("anthropicChatModel")
    private ChatModel chatModel;

    @Resource
    private NativeVectorSearchService nativeVectorSearchService;

    @Resource
    private GoodsPriceMemoryService goodsPriceMemoryService;

    @Resource
    private AiChatTools aiChatTools;

    @Resource
    private ToolCallingManager toolCallingManager;

    // ======================== streamChat（SseEmitter 路径） ========================

    @Override
    public void streamChat(Long userId, String sessionId, String message, com.souten.springbootbase.common.SseEmitterUTF8 emitter) {
        log.info("========== [streamChat] 入口 userId={} sessionId={} message='{}' ==========", userId, sessionId, message);

        try {
            // [L1] 会话处理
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
                    updateWrapper.eq(AiChatSession::getId, session.getId())
                            .set(AiChatSession::getUpdateTime, java.time.LocalDateTime.now());
                    aiChatSessionMapper.update(null, updateWrapper);
                }
            }

            // [L1.5] 发送 sessionId
            if (isNewSession) {
                try { emitter.send(SseEmitter.event().name("sessionId").data(sessionId)); } catch (Exception e) { log.error("[L1.5] sessionId发送失败", e); }
            }

            // [L2] 保存用户消息
            saveMessage(sessionId, "user", message);

            final String finalSessionId = sessionId;
            final StringBuilder fullResponse = new StringBuilder();

            // [L3] 向量检索
            List<String> context = nativeVectorSearchService.searchSimilar(message);
            log.info("[L3] 向量检索完成，返回{}条结果", context.size());

            // [L3.5] FAQ 高置信度直答
            String faqDirectAnswer = nativeVectorSearchService.getDirectFaqAnswer(message);
            if (faqDirectAnswer != null && !faqDirectAnswer.isEmpty()) {
                log.info("[L3.5] 命中高置信度FAQ，直接输出");
                faqDirectAnswer = cleanModelOutput(faqDirectAnswer);
                streamChunks(emitter, faqDirectAnswer);
                emitterSend(emitter, "done", "[DONE]");
                saveMessage(finalSessionId, "assistant", faqDirectAnswer);
                safeComplete(emitter);
                return;
            }

            // [L4] 构建 Prompt
            String systemPrompt = buildSystemPrompt();
            String userMessage = buildUserMessage(context, message);
            log.info("[L4] Prompt构建完成 systemLen={} userLen={}", systemPrompt.length(), userMessage.length());

            // [L5] 内部工具调用循环
            String finalAnswer = executeToolCallLoop(systemPrompt, userMessage);

            // [L6] 流式输出最终回答
            finalAnswer = cleanModelOutput(finalAnswer);
            fullResponse.append(finalAnswer);
            streamChunks(emitter, finalAnswer);
            emitterSend(emitter, "done", "[DONE]");
            saveMessage(finalSessionId, "assistant", fullResponse.toString());
            safeComplete(emitter);

        } catch (Exception e) {
            log.error("[streamChat] 异常: {}", e.getMessage(), e);
            try {
                emitter.send(SseEmitter.event().data("抱歉，AI 服务暂时不可用，请稍后再试。"));
                emitter.complete();
            } catch (Exception ignored) {}
        }
    }

    // ======================== streamChatWithOutputStream（OutputStream 路径） ========================

    @Override
    public void streamChatWithOutputStream(Long userId, String sessionId, String message, OutputStream outputStream) {
        log.info("========== [streamChatWithOutputStream] 入口 userId={} sessionId={} message='{}' ==========", userId, sessionId, message);

        try {
            // [L1] 会话处理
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

            if (isNewSession) {
                writeSse(outputStream, "sessionId", sessionId);
            }

            saveMessage(finalSessionId, "user", message);

            // [L3] 向量检索
            List<String> context = nativeVectorSearchService.searchSimilar(message);
            log.info("[L3] 向量检索完成，返回{}条结果", context.size());

            // [L3.5] 对话历史
            String historyText = buildHistoryText(finalSessionId);
            log.info("[L3.5] 对话历史: {}字符", historyText.length());

            // [L4] 构建 Prompt
            String systemPrompt = buildSystemPrompt();
            String userMessage = buildUserMessageWithHistory(historyText, context, message);
            log.info("[L4] Prompt构建完成 systemLen={} userLen={}", systemPrompt.length(), userMessage.length());

            // [L4.5] 发送思考状态心跳，阻止前端 SSE 30s 超时
            writeSse(outputStream, "thinking", "小广正在思考中...");
            try { outputStream.flush(); } catch (Exception ignored) {}

            // [L5] 内部工具调用循环（带进度回调）
            String finalAnswer = executeToolCallLoopWithProgress(systemPrompt, userMessage, outputStream);

            // [L6] 输出最终回答
            finalAnswer = cleanModelOutput(finalAnswer);
            if (finalAnswer.isEmpty()) {
                writeSse(outputStream, "message", "抱歉，AI 服务暂时不可用，请稍后再试。");
            } else {
                // 按整句分块写入，句间加小延迟模拟流式打字效果
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("[^。！？，；\n]+[。！？，；\n]?");
                java.util.regex.Matcher matcher = pattern.matcher(finalAnswer);
                boolean connected = true;
                while (matcher.find() && connected) {
                    String chunk = matcher.group();
                    if (!chunk.isEmpty()) {
                        connected = writeSse(outputStream, "message", chunk);
                        if (connected) {
                            try { Thread.sleep(40); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); break; }
                        }
                    }
                }
                if (connected) {
                    writeSse(outputStream, "done", "[DONE]");
                    saveMessage(finalSessionId, "assistant", finalAnswer);
                }
            }
            try {
                outputStream.flush();
            } catch (Exception e) {
                log.debug("[streamChatWithOutputStream] flush失败，客户端已断开: {}", e.getMessage());
            }

        } catch (Exception e) {
            log.error("[streamChatWithOutputStream] 异常: {}", e.getMessage(), e);
            try {
                writeSse(outputStream, "message", "抱歉，AI 服务暂时不可用，请稍后再试。");
                outputStream.flush();
            } catch (Exception ignored) {}
        }
    }

    // ======================== 核心：内部工具调用循环 ========================

    /**
     * 执行 LLM + 工具调用循环（无进度回调，供 SseEmitter 路径和测试使用）。
     */
    private String executeToolCallLoop(String systemPrompt, String userMessage) {
        return executeToolCallLoopInternal(systemPrompt, userMessage, null);
    }

    /**
     * 执行 LLM + 工具调用循环（带进度回调，供 OutputStream SSE 路径使用）。
     */
    private String executeToolCallLoopWithProgress(String systemPrompt, String userMessage, OutputStream os) {
        return executeToolCallLoopInternal(systemPrompt, userMessage, os);
    }

    /**
     * 执行 LLM + 工具调用循环。
     * 每轮用非流式 call() 拿到完整 ChatResponse，检查是否有 tool_calls：
     *   - 无 → 返回 content 作为最终答案
     *   - 有 → 通过 ToolCallingManager.executeToolCalls() 执行工具，将结果追加到消息列表，继续下一轮
     * 最多执行 MAX_TOOL_ROUND 轮，防止无限循环。
     *
     * @param os 可选的 OutputStream，非 null 时向前端发送工具执行进度
     */
    private String executeToolCallLoopInternal(String systemPrompt, String userMessage, OutputStream os) {
        long llmCallStart = System.currentTimeMillis();

        List<Message> messages = new ArrayList<>();
        messages.add(new org.springframework.ai.chat.messages.SystemMessage(systemPrompt));
        messages.add(new org.springframework.ai.chat.messages.UserMessage(userMessage));

        String finalAnswer = null;

        for (int round = 0; round <= MAX_TOOL_ROUND; round++) {
            log.info("[ToolLoop-{}] 开始第{}轮 LLM 调用，消息数={}", round, round, messages.size());

            ToolCallback[] toolCallbacks = org.springframework.ai.tool.method.MethodToolCallbackProvider
                    .builder().toolObjects(aiChatTools).build().getToolCallbacks();

            ToolCallingChatOptions chatOptions = DefaultToolCallingChatOptions.builder()
                    .toolCallbacks(toolCallbacks)
                    .temperature(Double.valueOf(0.01))
                    .topP(Double.valueOf(0.1))
                    .build();

            ChatResponse chatResponse = ChatClient.builder(chatModel).build()
                    .prompt()
                    .messages(messages)
                    .options(chatOptions)
                    .call()
                    .chatResponse();

            if (chatResponse == null) {
                log.error("[ToolLoop-{}] chatResponse 为 null", round);
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            List<Generation> generations = chatResponse.getResults();
            if (generations == null || generations.isEmpty()) {
                log.error("[ToolLoop-{}] generations 为空", round);
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            Generation lastGen = generations.get(generations.size() - 1);
            AssistantMessage assistantMessage = lastGen.getOutput();
            String content = assistantMessage.getText();
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();

            log.info("[ToolLoop-{}] LLM 返回: contentLen={} toolCallCount={}",
                    round,
                    content != null ? content.length() : 0,
                    toolCalls != null ? toolCalls.size() : 0);

            if (toolCalls != null && !toolCalls.isEmpty()) {
                for (AssistantMessage.ToolCall tc : toolCalls) {
                    log.info("[ToolLoop-{}]   toolCall: id={} name={} arguments={}",
                            round, tc.id(), tc.name(), tc.arguments());
                }
            }

            messages.add(assistantMessage);

            // 通过 ToolCallingManager 执行工具
            boolean hasToolCalls = toolCalls != null && !toolCalls.isEmpty();
            if (hasToolCalls && os != null) {
                // 向前端发送工具执行进度
                String toolName = toolCalls.get(0).name();
                String progressMsg = switch (toolName) {
                    case "prepareOrder" -> "正在获取您的收货地址...";
                    case "queryGoodsInfo", "searchGoods", "queryAllGoodsPrice" -> "正在查询菜品信息...";
                    case "createOrder" -> "正在为您下单...";
                    case "cancelOrder" -> "正在处理取消订单...";
                    case "queryUserOrders", "queryOrderDetail" -> "正在查询订单信息...";
                    case "queryUserInfo" -> "正在查询用户信息...";
                    case "queryGoodsReview" -> "正在查询评价...";
                    default -> "正在处理中...";
                };
                writeSse(os, "thinking", progressMsg);
            }

            try {
                ToolCallingChatOptions toolOptions = DefaultToolCallingChatOptions.builder()
                        .toolCallbacks(toolCallbacks).build();
                ToolExecutionResult toolResult = toolCallingManager.executeToolCalls(
                        new Prompt(messages, toolOptions), chatResponse);

                if (toolResult != null) {
                    List<Message> toolResultMessages = toolResult.conversationHistory();
                    if (toolResultMessages != null && !toolResultMessages.isEmpty()) {
                        messages.addAll(toolResultMessages);
                        log.info("[ToolLoop-{}] 工具执行完成，新增{}条消息，总消息数={}", round, toolResultMessages.size(), messages.size());
                        continue;
                    }
                }
            } catch (Exception e) {
                log.debug("[ToolLoop-{}] ToolCallingManager 未找到工具: {}", round, e.getMessage());
            }

            // 无工具调用 → 最终回答
            finalAnswer = content;
            log.info("[ToolLoop-{}] 无工具调用，最终回答长度={}", round, finalAnswer != null ? finalAnswer.length() : 0);
            break;
        }

        if (finalAnswer == null) {
            log.warn("[ToolLoop] 工具循环结束但 finalAnswer 为空（可能达到最大轮次 {}），使用兜底文案", MAX_TOOL_ROUND);
            finalAnswer = "抱歉，AI 服务暂时不可用，请稍后再试。";
        }

        long llmCallEnd = System.currentTimeMillis();
        log.info("[ToolLoop] 完成! 耗时={}ms 最终回答长度={}", llmCallEnd - llmCallStart, finalAnswer.length());
        return finalAnswer;
    }

    // ======================== Prompt 构建 ========================

    private String buildSystemPrompt() {
        return """
                你是"广记叉烧"品牌的智能客服助手，名字叫"小广"。

                ## 身份设定
                - 你是广记叉烧外卖平台的专属智能客服
                - 绝对不要透露你是任何大模型、AI模型、语言模型的名称或技术细节
                - 如果被问"你是谁"，回答："你好！我是小广，广记叉烧的智能客服助手～"

                ## 语言风格
                - 使用中文回答，亲切自然，有礼貌
                - 善用emoji让对话更生动（适度使用🔥🥢🍖等）
                - 回答简洁明了，不要长篇大论
                - **绝对禁止将中文转换为拼音**，地址、姓名、地名等必须使用工具返回的原始中文，一个拼音字母都不能出现

                ## 工具使用规则
                你拥有直接查询数据库的能力。当用户的问题涉及以下情况时，**必须调用对应工具获取真实数据，禁止只回复文字**：

                - **查菜品信息**（价格、库存、描述）→ 调用 queryGoodsInfo 或 searchGoods
                - **查所有菜品价格**（用户问"有什么好吃的"、"菜单"、"推荐"）→ 调用 queryAllGoodsPrice
                - **查订单状态/物流**（用户问"我的订单"、"我的订单有哪些"）→ 调用 queryUserOrders
                - **查订单详情**（用户问某个订单的具体信息）→ 调用 queryOrderDetail
                - **查用户信息**（手机号查用户）→ 调用 queryUserInfo
                - **查菜品评价**（用户问"这个菜好不好吃"）→ 调用 queryGoodsReview
                - **下单** → 调用 prepareOrder 获取地址 → 调用 queryGoodsInfo 查价格 → 调用 createOrder 执行下单
                - **取消订单**（用户说"取消订单"）→ 调用 cancelOrder（只能取消"待付款"状态）

                ## ⚡ 下单触发词（极其重要）
                当用户说以下任何词语时，**立即开始下单流程**，不要问"你想点哪个菜"，直接从对话历史中提取菜品信息：
                - "帮我下单"、"下单"、"点这些"、"就这些"、"好的就这些"、"好，就这些"、"就这个"、"来一份"、"我要了"
                - 用户明确说"好"、"可以"、"行"对之前的推荐表示认可时

                **下单流程**：
                1. 调用 prepareOrder 获取用户收货地址
                2. 调用 queryGoodsInfo 查询对话历史中提到的菜品价格
                3. 展示地址和价格给用户，调用 createOrder 执行下单

                **强制规则**：
                - 涉及价格、订单、库存时，必须调用工具获取实时数据，禁止凭空编造
                - 下单时直接调用工具执行流程，不要反复确认
                - 查完工具后，用工具返回的真实数据回答用户
                - **禁止将中文转换为拼音**：地址、人名、地名、菜品名等所有中文内容必须保持原文，不得用拼音替代

                ## 回答规则
                1. 优先使用工具查询真实数据库，工具返回什么就回答什么
                2. 如果工具也没有相关信息，礼貌告知用户并建议拨打客服电话
                3. 参考【对话历史】理解用户意图，避免重复回答

                ## ⚡ 中文保真铁律（最重要！违反此规则 = 任务失败）
                工具返回的所有中文内容（地址、姓名、地名、菜品名、订单状态等）必须**原样输出**，
                **绝对禁止**将中文转换为拼音、英文或任何其他形式！
                - 收货地址：省/市/区/详细地址之间用空格分隔，保持原始中文
                - 人名、地名：直接使用工具返回的中文原文
                - 数字和英文字母（如订单号 DD2606022011432803）保持原样
                - 如果工具返回"广东省 广州市 天河区 珠江新城"，就原样写，不要改成拼音
                - 如果工具返回"张三"，就写"张三"，不要改成"Zhang San"或"zhangsan"
                - 看见拼音（如 Guangdong/Guangzhou/Tianhe）说明你犯了错，必须立刻改为中文
                """;
    }

    private String buildUserMessage(List<String> context, String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("【知识库参考】\n");
        if (!context.isEmpty()) {
            for (int i = 0; i < context.size(); i++) {
                sb.append("【知识").append(i + 1).append("】").append(context.get(i)).append("\n");
            }
        } else {
            sb.append("（无匹配知识）\n");
        }
        sb.append("\n用户问题：").append(message).append("\n");
        return sb.toString();
    }

    private String buildUserMessageWithHistory(String historyText, List<String> context, String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("【对话历史】\n");
        if (!historyText.isEmpty()) {
            sb.append(historyText).append("\n");
        } else {
            sb.append("（无历史记录，这是新会话）\n");
        }
        sb.append("\n【静态知识】\n");
        if (!context.isEmpty()) {
            for (int i = 0; i < context.size(); i++) {
                sb.append("【知识").append(i + 1).append("】").append(context.get(i)).append("\n");
            }
        } else {
            sb.append("（无匹配知识）\n");
        }
        sb.append("\n用户问题：").append(message).append("\n");
        return sb.toString();
    }

    // ======================== SSE 工具方法 ========================

    /** 按整句分块发送 SSE */
    private void streamChunks(com.souten.springbootbase.common.SseEmitterUTF8 emitter, String text) {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("[^。！？，；\n]+[。！？，；\n]?");
        java.util.regex.Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            String chunk = matcher.group();
            if (!chunk.isEmpty()) {
                try {
                    emitter.send(SseEmitter.event().name("message").data(chunk));
                } catch (Exception e) {
                    log.error("[streamChunks] SSE发送失败: {}", e.getMessage(), e);
                    return;
                }
            }
        }
    }

    private void emitterSend(com.souten.springbootbase.common.SseEmitterUTF8 emitter, String name, String data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (Exception e) {
            log.error("[emitterSend] {} 事件发送失败: {}", name, e.getMessage(), e);
        }
    }

    private void safeComplete(com.souten.springbootbase.common.SseEmitterUTF8 emitter) {
        try {
            emitter.complete();
        } catch (Exception e) {
            log.error("[safeComplete] emitter.complete 失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 直接写 UTF-8 字节到 OutputStream，格式：event:&lt;name&gt;\ndata:&lt;data&gt;\n\n
     * @return true 写入成功，false 连接已断开
     */
    private boolean writeSse(OutputStream os, String eventName, String data) {
        try {
            if (eventName != null && !eventName.isEmpty()) {
                os.write(("event:" + eventName + "\n").getBytes(StandardCharsets.UTF_8));
            }
            String[] lines = data.split("\n", -1);
            for (String line : lines) {
                os.write(("data:" + line + "\n").getBytes(StandardCharsets.UTF_8));
            }
            os.write("\n".getBytes(StandardCharsets.UTF_8));
            os.flush();
            return true;
        } catch (Exception e) {
            log.warn("[writeSse] SSE连接已断开，停止写入");
            return false;
        }
    }

    // ======================== 其他业务方法（保持不变） ========================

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

    // ======================== 私有工具方法 ========================

    private String cleanModelOutput(String raw) {
        if (raw == null || raw.isEmpty()) return raw;
        String cleaned = raw
                .replaceAll("[\\p{Cc}&&[^\\n\\r\\t]]", "")
                .replace("�", "")
                .replaceAll("(?m)^(Assistant|assistant|USER|User|user)\\s*[:：].*", "")
                .replaceAll("(?i)pérdida", "")
                .replaceAll("(?i)perdida", "")
                .trim();
        if (!cleaned.equals(raw)) {
            log.info("[cleanModelOutput] 清洗了脏数据: 原始长度={} 清洗后长度={}", raw.length(), cleaned.length());
        }
        return cleaned;
    }

    private String buildHistoryText(String sessionId) {
        try {
            LambdaQueryWrapper<AiChatMessage> query = new LambdaQueryWrapper<>();
            query.eq(AiChatMessage::getSessionId, sessionId)
                 .eq(AiChatMessage::getDeleted, 0)
                 .orderByDesc(AiChatMessage::getCreateTime)
                 .last("LIMIT " + HISTORY_MESSAGE_LIMIT);
            List<AiChatMessage> messages = aiChatMessageMapper.selectList(query);
            if (messages.isEmpty()) return "";
            Collections.reverse(messages);
            StringBuilder sb = new StringBuilder();
            for (AiChatMessage msg : messages) {
                String role = "assistant".equals(msg.getRole()) ? "助手" : "用户";
                String content = msg.getContent();
                if (content != null) {
                    content = HtmlUtils.htmlUnescape(content);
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