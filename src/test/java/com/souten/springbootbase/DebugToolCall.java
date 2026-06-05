// 临时调试：直接调用 ChatModel 查看原始响应
package com.souten.springbootbase;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.model.tool.DefaultToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
class DebugToolCall {
    @Autowired
    @Qualifier("anthropicChatModel")
    private ChatModel chatModel;

    @Test
    void debugRawResponse() {
        String systemPrompt = """
            你是"广记叉烧"品牌的智能客服助手。
            
            ## 当前用户信息
            - 用户ID：4
            
            ## 工具使用规则
            - **查菜品信息** → 调用 queryGoodsInfo
            - **查所有菜品价格** → 调用 queryAllGoodsPrice
            - **下单** → 先调 prepareOrder，再调 createOrder
            
            **强制规则**：涉及价格、订单时，必须调用工具获取实时数据。
            """;

        String userMessage = "帮我查一下蜜汁叉烧的价格";

        // 不注册工具，先看 LLM 原始响应
        ChatResponse response = ChatClient.builder(chatModel).build()
                .prompt()
                .messages(
                    new org.springframework.ai.chat.messages.SystemMessage(systemPrompt),
                    new org.springframework.ai.chat.messages.UserMessage(userMessage)
                )
                .call()
                .chatResponse();

        if (response != null && response.getResults() != null) {
            var gen = response.getResults().get(0);
            var msg = gen.getOutput();
            System.out.println("=== 原始 content ===");
            System.out.println(msg.getText());
            System.out.println("=== toolCalls ===");
            System.out.println("toolCalls size: " + (msg.getToolCalls() != null ? msg.getToolCalls().size() : "null"));
            if (msg.getToolCalls() != null) {
                msg.getToolCalls().forEach(tc -> {
                    System.out.println("  id=" + tc.id() + " name=" + tc.name() + " args=" + tc.arguments());
                });
            }
            System.out.println("=== metadata ===");
            System.out.println("finishReason: " + gen.getMetadata().getFinishReason());
        }
    }
}
