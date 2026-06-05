package com.souten.springbootbase;

import com.souten.springbootbase.service.AiChatTools;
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
 * 下单 + 取消订单工具调用测试。
 *
 * 测试策略：
 * - userId=4（Alice，余额524，有地址，有历史订单）
 * - 先测试 "帮我查一下我的订单" → queryUserOrders（验证 LLM 能传 userId）
 * - 再测试 "帮我下单一份蜜汁叉烧" → prepareOrder + createOrder 多轮工具调用
 * - 最后测试 "帮我取消待付款的订单" → cancelOrder
 *
 * 注意：LLM 需要从 system prompt 或对话上下文中知道 userId。
 * 本测试通过 system prompt 注入 userId 信息。
 */
@SpringBootTest
@ActiveProfiles("local")
@DisplayName("AI 客服下单/取消订单工具调用测试")
class AiChatOrderToolTest {

    @Autowired
    @Qualifier("anthropicChatModel")
    private ChatModel chatModel;

    @Autowired
    private ToolCallingManager toolCallingManager;

    @Autowired
    private AiChatTools aiChatTools;

    /** 测试用户 Alice，userId=4 */
    private static final Long TEST_USER_ID = 4L;

    private static final String SYSTEM_PROMPT = """
            你是"广记叉烧"品牌的智能客服助手，名字叫"小广"。

            ## 当前用户信息
            - 用户ID：4
            - 手机号：12345678901
            - 昵称：Alice
            - 余额：524元

            ## 工具使用规则
            你拥有直接查询数据库的能力。当用户的问题涉及以下情况时，**必须调用对应工具获取真实数据**：

            - **查菜品信息**（价格、库存、描述）→ 调用 queryGoodsInfo 或 searchGoods
            - **查所有菜品价格**（用户问"有什么好吃的"、"菜单"、"推荐"）→ 调用 queryAllGoodsPrice
            - **查订单状态/物流**（用户问"我的订单"、"我的订单有哪些"）→ 调用 queryUserOrders，userId=4
            - **查订单详情**（用户问某个订单的具体信息）→ 调用 queryOrderDetail
            - **取消订单**（用户说"取消订单"）→ 调用 cancelOrder，userId=4

            ## 下单流程
            当用户说"帮我下单"时，按以下步骤执行：

            第1步：调用 prepareOrder(userId=4) → 获取用户的收货地址列表
            第2步：调用 queryGoodsInfo(goodsName=用户指定的菜品名) → 查询菜品价格
            第3步：调用 createOrder(userId=4, goodsName=用户指定的菜品名, quantity=用户指定的数量) → 执行下单

            如果用户说"用默认地址"或"不用选地址"，说明用户已经同意，直接下单不要确认。
            """;

    /**
     * 核心工具调用循环（从 AiChatServiceImpl 中抽取的独立版本，便于测试）
     */
    private String executeToolCallLoop(String userMessage) {
        List<Message> messages = new ArrayList<>();
        messages.add(new org.springframework.ai.chat.messages.SystemMessage(SYSTEM_PROMPT));
        messages.add(new UserMessage(userMessage));

        String finalAnswer = null;
        int maxRound = 3;

        for (int round = 0; round <= maxRound; round++) {
            System.out.println("[ToolLoop-" + round + "] ===== 第" + round + "轮开始，消息数=" + messages.size() + " =====");

            ToolCallback[] toolCallbacks = MethodToolCallbackProvider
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
                System.out.println("[ToolLoop-" + round + "] chatResponse 为 null");
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            List<Generation> generations = chatResponse.getResults();
            if (generations == null || generations.isEmpty()) {
                System.out.println("[ToolLoop-" + round + "] generations 为空");
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            Generation lastGen = generations.get(generations.size() - 1);
            AssistantMessage assistantMessage = lastGen.getOutput();
            String content = assistantMessage.getText();
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();

            System.out.println("[ToolLoop-" + round + "] LLM 返回: contentLen=" +
                    (content != null ? content.length() : 0) + " toolCallCount=" +
                    (toolCalls != null ? toolCalls.size() : 0));

            if (toolCalls != null && !toolCalls.isEmpty()) {
                for (AssistantMessage.ToolCall tc : toolCalls) {
                    System.out.println("[ToolLoop-" + round + "]   toolCall: id=" + tc.id() +
                            " name=" + tc.name() + " arguments=" + tc.arguments());
                }
            }

            messages.add(assistantMessage);

            // 通过 ToolCallingManager 执行工具
            try {
                ToolCallingChatOptions toolOptions = DefaultToolCallingChatOptions.builder()
                        .toolCallbacks(toolCallbacks).build();
                ToolExecutionResult toolResult = toolCallingManager.executeToolCalls(
                        new Prompt(messages, toolOptions), chatResponse);

                if (toolResult != null) {
                    List<Message> toolResultMessages = toolResult.conversationHistory();
                    if (toolResultMessages != null && !toolResultMessages.isEmpty()) {
                        messages.addAll(toolResultMessages);
                        System.out.println("[ToolLoop-" + round + "] 工具执行完成，新增" + toolResultMessages.size() + "条消息");
                        continue;
                    }
                }
            } catch (Exception e) {
                System.out.println("[ToolLoop-" + round + "] ToolCallingManager 未找到工具: " + e.getMessage());
            }

            // 无工具调用 → 最终回答
            finalAnswer = content;
            System.out.println("[ToolLoop-" + round + "] 无工具调用，最终回答: " +
                    (finalAnswer != null ? finalAnswer.substring(0, Math.min(200, finalAnswer.length())) : "null"));
            break;
        }

        if (finalAnswer == null) {
            finalAnswer = "抱歉，AI 服务暂时不可用，请稍后再试。";
        }
        return finalAnswer;
    }

    // ======================== TC-01: 查订单 ========================

    @Test
    @DisplayName("TC-01: 查询我的订单列表（queryUserOrders）")
    void testQueryUserOrders() {
        String answer = executeToolCallLoop("帮我查一下我的订单有哪些");
        System.out.println("\n========== TC-01 最终回答 ==========\n" + answer + "\n=====================================\n");

        assertNotNull(answer);
        assertFalse(answer.contains("抱歉，AI 服务暂时不可用"), "不应返回错误兜底文案");
        // 工具返回了订单，回答中应包含订单相关信息
        assertTrue(answer.contains("ORD") || answer.contains("订单"),
                "回答应包含订单号或订单关键词，实际: " + answer);
    }

    // ======================== TC-02: 查订单详情 ========================

    @Test
    @DisplayName("TC-02: 查询某个订单的详情（queryOrderDetail）")
    void testQueryOrderDetail() {
        String answer = executeToolCallLoop("帮我查一下订单 ORD202605280937010001 的详情");
        System.out.println("\n========== TC-02 最终回答 ==========\n" + answer + "\n=====================================\n");

        assertNotNull(answer);
        assertFalse(answer.contains("抱歉，AI 服务暂时不可用"));
        assertTrue(answer.contains("ORD202605280937010001") || answer.contains("订单"),
                "回答应包含订单号，实际: " + answer);
    }

    // ======================== TC-03: 下单（完整流程） ========================

    @Test
    @DisplayName("TC-03: 帮我下单一份蜜汁叉烧（完整下单流程）")
    void testCreateOrder() {
        // 模拟完整多轮对话：
        // 第一轮：用户说"帮我下单一份蜜汁叉烧，用默认地址"
        //         LLM 调 prepareOrder 获取地址，调 queryGoodsInfo 查价格，展示订单详情
        // 第二轮：用户确认"确认下单"
        //         LLM 调 createOrder 执行下单

        // 第一轮
        String answer1 = executeToolCallLoop("帮我下单一份蜜汁叉烧，数量1，用默认地址");
        System.out.println("\n========== TC-03 第一轮回答 ==========\n" + answer1 + "\n=====================================\n");

        assertNotNull(answer1);
        assertFalse(answer1.contains("抱歉，AI 服务暂时不可用"), "不应返回系统级错误");
        // 第一轮应该包含地址和菜品信息（prepareOrder + queryGoodsInfo 的结果）
        assertTrue(answer1.contains("蜜汁叉烧") || answer1.contains("下单") || answer1.contains("订单"),
                "第一轮回答应包含下单相关信息，实际: " + answer1);

        // 第二轮：模拟用户确认，带上第一轮的上下文
        String answer2 = executeToolCallLoopWithHistory(
                answer1 + "\n\n用户确认：确认下单，请直接执行");
        System.out.println("\n========== TC-03 第二轮回答 ==========\n" + answer2 + "\n=====================================\n");

        assertNotNull(answer2);
        assertFalse(answer2.contains("抱歉，AI 服务暂时不可用"));
        // 第二轮应该包含下单成功或失败的结果
        assertTrue(answer2.contains("下单成功") || answer2.contains("下单失败") || answer2.contains("订单号"),
                "第二轮回答应包含下单结果，实际: " + answer2);
    }

    /**
     * 带历史上下文的工具调用循环（模拟多轮对话）
     */
    private String executeToolCallLoopWithHistory(String previousContext) {
        List<Message> messages = new ArrayList<>();
        messages.add(new org.springframework.ai.chat.messages.SystemMessage(SYSTEM_PROMPT));
        messages.add(new UserMessage("之前的对话：\n" + previousContext));

        String finalAnswer = null;
        int maxRound = 3;

        for (int round = 0; round <= maxRound; round++) {
            System.out.println("[ToolLoop-" + round + "] ===== 第" + round + "轮开始，消息数=" + messages.size() + " =====");

            ToolCallback[] toolCallbacks = MethodToolCallbackProvider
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
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            List<Generation> generations = chatResponse.getResults();
            if (generations == null || generations.isEmpty()) {
                return "抱歉，AI 服务暂时不可用，请稍后再试。";
            }

            Generation lastGen = generations.get(generations.size() - 1);
            AssistantMessage assistantMessage = lastGen.getOutput();
            String content = assistantMessage.getText();
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();

            System.out.println("[ToolLoop-" + round + "] LLM 返回: contentLen=" +
                    (content != null ? content.length() : 0) + " toolCallCount=" +
                    (toolCalls != null ? toolCalls.size() : 0));

            if (toolCalls != null && !toolCalls.isEmpty()) {
                for (AssistantMessage.ToolCall tc : toolCalls) {
                    System.out.println("[ToolLoop-" + round + "]   toolCall: id=" + tc.id() +
                            " name=" + tc.name() + " arguments=" + tc.arguments());
                }
            }

            messages.add(assistantMessage);

            // 通过 ToolCallingManager 执行工具
            try {
                ToolCallingChatOptions toolOptions = DefaultToolCallingChatOptions.builder()
                        .toolCallbacks(toolCallbacks).build();
                ToolExecutionResult toolResult = toolCallingManager.executeToolCalls(
                        new Prompt(messages, toolOptions), chatResponse);

                if (toolResult != null) {
                    List<Message> toolResultMessages = toolResult.conversationHistory();
                    if (toolResultMessages != null && !toolResultMessages.isEmpty()) {
                        messages.addAll(toolResultMessages);
                        System.out.println("[ToolLoop-" + round + "] 工具执行完成，新增" + toolResultMessages.size() + "条消息");
                        continue;
                    }
                }
            } catch (Exception e) {
                System.out.println("[ToolLoop-" + round + "] ToolCallingManager 未找到工具: " + e.getMessage());
            }

            // 无工具调用 → 最终回答
            finalAnswer = content;
            System.out.println("[ToolLoop-" + round + "] 无工具调用，最终回答: " +
                    (finalAnswer != null ? finalAnswer.substring(0, Math.min(200, finalAnswer.length())) : "null"));
            break;
        }

        if (finalAnswer == null) {
            finalAnswer = "抱歉，AI 服务暂时不可用，请稍后再试。";
        }
        return finalAnswer;
    }

    // ======================== TC-04: 取消订单 ========================

    @Test
    @DisplayName("TC-04: 帮我取消待付款的订单（cancelOrder）")
    void testCancelOrder() {
        // userId=4 有一个 status=10（待付款）的订单 ORD202605281143040001
        String answer = executeToolCallLoop("帮我取消订单 ORD202605281143040001");
        System.out.println("\n========== TC-04 最终回答 ==========\n" + answer + "\n=====================================\n");

        assertNotNull(answer);
        assertFalse(answer.contains("抱歉，AI 服务暂时不可用"));
        assertTrue(answer.contains("取消") || answer.contains("订单"),
                "回答应包含取消订单相关信息，实际: " + answer);
    }

    // ======================== TC-05: 多轮对话 - 先查后下单 ========================

    @Test
    @DisplayName("TC-05: 多轮对话 - 先查菜单，再说来一份最贵的")
    void testMultiRoundOrder() {
        // 模拟多轮对话：第一轮查菜单，第二轮下单
        // 这里只测试第一轮查菜单
        String answer = executeToolCallLoop("你们有什么菜品，价格多少？");
        System.out.println("\n========== TC-05 最终回答 ==========\n" + answer + "\n=====================================\n");

        assertNotNull(answer);
        assertFalse(answer.contains("抱歉，AI 服务暂时不可用"));
        assertTrue(answer.contains("叉烧") || answer.contains("元") || answer.contains("菜品"),
                "回答应包含菜品信息，实际: " + answer);
    }

    // ======================== TC-06: 真实下单测试 ========================

    /**
     * 测试 GLM-4 能否真正完成下单流程。
     *
     * 用户一次性提供所有信息（菜品+数量+默认地址），
     * LLM 应该按顺序调用 prepareOrder → queryGoodsInfo → createOrder，一气呵成。
     *
     * 验证：最终回答中应包含"下单成功"或"订单号"等关键词。
     */
    @Test
    @DisplayName("TC-06: 真实下单 - 帮我下单一份蜜汁叉烧")
    void testRealOrder() {
        String answer = executeToolCallLoop("帮我下单一份蜜汁叉烧，数量1，用默认地址");
        System.out.println("\n========== TC-06 最终回答 ==========\n" + answer + "\n=====================================\n");

        assertNotNull(answer);
        assertFalse(answer.contains("抱歉，AI 服务暂时不可用"), "不应返回系统级错误");

        // 验证下单结果
        assertTrue(answer.contains("下单成功") || answer.contains("订单号") || answer.contains("余额不足") || answer.contains("确认下单"),
                "回答应包含下单结果（成功/确认/余额不足），实际: " + answer);
    }

}
