package com.souten.springbootbase;

import com.souten.springbootbase.service.AiChatTools;
import com.souten.springbootbase.service.impl.AiChatServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.DefaultToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内部工具调用循环测试。
 * 直接测试 executeToolCallLoop 的核心逻辑，不依赖 HTTP / SSE。
 *
 * 测试策略：
 * - 用 queryAllGoodsPrice（无参数）验证 LLM 能稳定触发工具调用
 * - 用 queryGoodsInfo（单参数）验证 LLM 能正确传参
 * - 验证工具执行后结果被正确组装回消息并二次调用 LLM
 */
@SpringBootTest
@ActiveProfiles("local")
@DisplayName("AI 客服内部工具调用循环测试")
class AiChatToolCallLoopTest {

    @Autowired
    @Qualifier("anthropicChatModel")
    private ChatModel chatModel;

    @Autowired
    private ToolCallingManager toolCallingManager;

    @Autowired
    private AiChatTools aiChatTools;

    /** 工具调用最大轮次 */
    private static final int MAX_TOOL_ROUND = 3;

    private String systemPrompt;

    @BeforeEach
    void setUp() {
        systemPrompt = """
                你是"广记叉烧"品牌的智能客服助手，名字叫"小广"。

                ## 身份设定
                - 你是广记叉烧外卖平台的专属智能客服
                - 绝对不要透露你是任何大模型、AI模型、语言模型的名称或技术细节

                ## 工具使用规则
                你拥有直接查询数据库的能力。当用户的问题涉及以下情况时，**必须调用对应工具获取真实数据**：
                - **查所有菜品价格**（用户问"有什么好吃的"、"菜单"、"价格表"）→ 调用 queryAllGoodsPrice
                - **查单个菜品信息**（用户问"叉烧饭多少钱"）→ 调用 queryGoodsInfo
                - **搜索菜品**（用户问"有没有牛肉"）→ 调用 searchGoods

                **强制规则**：涉及价格、菜品信息时，必须调用工具获取实时数据，禁止凭空编造。
                """;
    }

    // ======================== 核心：复现 executeToolCallLoop 逻辑 ========================

    /**
     * 执行工具调用循环（从 AiChatServiceImpl.executeToolCallLoop 复制）
     */
    private String executeToolCallLoop(String userMessage) {
        long llmCallStart = System.currentTimeMillis();

        List<Message> messages = new ArrayList<>();
        messages.add(new org.springframework.ai.chat.messages.SystemMessage(systemPrompt));
        messages.add(new UserMessage(userMessage));

        String finalAnswer = null;

        for (int round = 0; round <= MAX_TOOL_ROUND; round++) {
            System.out.println("\n[ToolLoop-" + round + "] ===== 第" + round + "轮开始 =====");
            System.out.println("[ToolLoop-" + round + "] 当前消息数=" + messages.size());

            // 将 @Tool 标注的 bean 转为 ToolCallback[]
            ToolCallback[] toolCallbacks = MethodToolCallbackProvider
                    .builder().toolObjects(aiChatTools).build().getToolCallbacks();

            // 构建带 toolCallbacks 的 ChatOptions
            ToolCallingChatOptions chatOptions = DefaultToolCallingChatOptions.builder()
                    .toolCallbacks(toolCallbacks)
                    .temperature(Double.valueOf(0.01))
                    .topP(Double.valueOf(0.1))
                    .build();

            // 非流式调用
            ChatResponse chatResponse = ChatClient.builder(chatModel).build()
                    .prompt()
                    .messages(messages)
                    .options(chatOptions)
                    .call()
                    .chatResponse();

            assertNotNull(chatResponse, "[ToolLoop-" + round + "] chatResponse 不应为 null");

            List<Generation> generations = chatResponse.getResults();
            assertFalse(generations == null || generations.isEmpty(),
                    "[ToolLoop-" + round + "] generations 不应为空");

            Generation lastGen = generations.get(generations.size() - 1);
            AssistantMessage assistantMessage = lastGen.getOutput();
            String content = assistantMessage.getText();
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();

            System.out.println("[ToolLoop-" + round + "] LLM 返回: contentLen=" +
                    (content != null ? content.length() : 0) +
                    " toolCallCount=" + (toolCalls != null ? toolCalls.size() : 0));

            if (toolCalls != null && !toolCalls.isEmpty()) {
                for (AssistantMessage.ToolCall tc : toolCalls) {
                    System.out.println("[ToolLoop-" + round + "]   toolCall: id=" + tc.id() +
                            " name=" + tc.name() + " arguments=" + tc.arguments());
                }
            }

            messages.add(assistantMessage);

            // 无工具调用 → 最终回答
            if (toolCalls == null || toolCalls.isEmpty()) {
                finalAnswer = content;
                System.out.println("[ToolLoop-" + round + "] ✅ 无工具调用，最终回答: " +
                        (finalAnswer != null ? finalAnswer.substring(0, Math.min(200, finalAnswer.length())) : "null"));
                break;
            }

            // 有工具调用 → 执行
            System.out.println("[ToolLoop-" + round + "] ⚡ 检测到" + toolCalls.size() + "个工具调用，执行中...");

            ToolCallingChatOptions toolOptions = DefaultToolCallingChatOptions.builder()
                    .toolCallbacks(toolCallbacks)
                    .build();

            ToolExecutionResult toolResult = toolCallingManager.executeToolCalls(
                    new Prompt(messages, toolOptions),
                    chatResponse
            );

            assertNotNull(toolResult, "[ToolLoop-" + round + "] ToolExecutionResult 不应为 null");

            List<Message> toolResultMessages = toolResult.conversationHistory();
            if (toolResultMessages != null && !toolResultMessages.isEmpty()) {
                messages.addAll(toolResultMessages);
                System.out.println("[ToolLoop-" + round + "] ✅ 工具执行完成，新增" +
                        toolResultMessages.size() + "条消息，总消息数=" + messages.size());
            } else {
                System.out.println("[ToolLoop-" + round + "] ⚠️ conversationHistory 为空");
            }
        }

        if (finalAnswer == null) {
            finalAnswer = "抱歉，AI 服务暂时不可用，请稍后再试。";
        }

        long elapsed = System.currentTimeMillis() - llmCallStart;
        System.out.println("\n[ToolLoop] 总耗时=" + elapsed + "ms 最终回答长度=" + finalAnswer.length());
        return finalAnswer;
    }

    // ======================== 测试用例 ========================

    @Test
    @DisplayName("TC-01: queryAllGoodsPrice — 查询所有菜品价格（无参数工具）")
    void testQueryAllGoodsPrice() {
        String result = executeToolCallLoop("请帮我查一下你们店所有菜品的价格");

        System.out.println("\n========== TC-01 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result, "结果不应为 null");
        assertFalse(result.isEmpty(), "结果不应为空");
        // 工具返回了菜品价格表，结果中应包含价格信息
        assertTrue(result.contains("元") || result.contains("菜品"),
                "结果应包含价格或菜品信息，实际: " + result);
    }

    @Test
    @DisplayName("TC-02: queryGoodsInfo — 查询单个菜品信息（单参数工具）")
    void testQueryGoodsInfo() {
        String result = executeToolCallLoop("叉烧饭多少钱一份？");

        System.out.println("\n========== TC-02 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result);
        assertFalse(result.isEmpty());
        // 工具返回了叉烧饭的价格信息
        assertTrue(result.contains("叉烧饭") || result.contains("元"),
                "结果应包含叉烧饭或价格信息，实际: " + result);
    }

    @Test
    @DisplayName("TC-03: searchGoods — 关键词搜索菜品")
    void testSearchGoods() {
        String result = executeToolCallLoop("你们有没有牛肉相关的菜品？");

        System.out.println("\n========== TC-03 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result);
        assertFalse(result.isEmpty());
        // 工具返回了搜索结果
        assertTrue(result.contains("牛肉") || result.contains("找到") || result.contains("菜品"),
                "结果应包含牛肉或搜索结果，实际: " + result);
    }

    @Test
    @DisplayName("TC-04: 多轮工具调用 — 先查价格再问推荐")
    void testMultiRoundToolCall() {
        // 这个请求可能触发：先 queryAllGoodsPrice 获取价格，然后 LLM 基于结果推荐
        String result = executeToolCallLoop("你们店最贵的菜是什么？请告诉我价格和名称");

        System.out.println("\n========== TC-04 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result);
        assertFalse(result.isEmpty());
        // 至少应该包含价格信息
        assertTrue(result.contains("元") || result.contains("价格"),
                "结果应包含价格信息，实际: " + result);
    }

    @Test
    @DisplayName("TC-05: 纯知识问答 — 不触发工具调用")
    void testNoToolCall() {
        // 这个问题不涉及价格/菜品查询，LLM 应该直接回答
        String result = executeToolCallLoop("你们店的营业时间是什么时候？");

        System.out.println("\n========== TC-05 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result);
        assertFalse(result.isEmpty());
        // 知识库中没有营业时间信息，LLM 应该给出兜底回答
        assertTrue(result.length() > 10, "结果应有实质性内容");
    }

    @Test
    @DisplayName("TC-06: queryGoodsInfo — 查询梅菜扣肉")
    void testQueryGoodsInfoMeiCaiKouRou() {
        String result = executeToolCallLoop("梅菜扣肉多少钱？");

        System.out.println("\n========== TC-06 最终结果 ==========");
        System.out.println(result);
        System.out.println("=====================================\n");

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertTrue(result.contains("梅菜扣肉") || result.contains("元"),
                "结果应包含梅菜扣肉或价格信息，实际: " + result);
    }
}
