package com.souten.springbootbase;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("local")
@Import(AiChatToolCallFormatTest.TestToolConfig.class)
@DisplayName("GLM-4 Tool Call 格式诊断测试")
class AiChatToolCallFormatTest {

    @Autowired
    @Qualifier("anthropicChatModel")
    private ChatModel chatModel;

    @Autowired
    private TestTool testTool;

    @Configuration
    static class TestToolConfig {
        @Bean
        public TestTool testTool() {
            return new TestTool();
        }
    }

    public static class TestTool {
        @Tool(description = "查询菜品价格。参数：菜品名称")
        public String queryPrice(@ToolParam(description = "菜品名称") String name) {
            return "【" + name + "】价格：25元";
        }
    }

    @Test
    @DisplayName("诊断 GLM-4 返回的 tool call 原始格式")
    void testToolCallFormat() {
        ChatClient client = ChatClient.builder(chatModel)
                .defaultTools(testTool)
                .build();

        // 用 call() 同步调用，拿到完整 ChatResponse
        ChatResponse response = client.prompt()
                .user("叉烧饭多少钱？")
                .options(OpenAiChatOptions.builder()
                        .temperature(0.01)
                        .topP(0.1)
                        .build())
                .call()
                .chatResponse();

        assertNotNull(response, "response 不应为 null");
        System.out.println("\n========== ChatResponse ==========");
        System.out.println("results.size: " + response.getResults().size());

        for (int i = 0; i < response.getResults().size(); i++) {
            Generation gen = response.getResults().get(i);
            System.out.println("\n--- Generation #" + i + " ---");
            System.out.println("metadata: " + gen.getMetadata());

            AssistantMessage output = gen.getOutput();
            System.out.println("output class: " + output.getClass().getName());
            System.out.println("output text: [" + output.getText() + "]");
            System.out.println("output toolCalls: " + output.getToolCalls());

            if (output.getToolCalls() != null) {
                for (AssistantMessage.ToolCall tc : output.getToolCalls()) {
                    System.out.println("  ToolCall:");
                    System.out.println("    id: [" + tc.id() + "]");
                    System.out.println("    name: [" + tc.name() + "]");
                    System.out.println("    type: [" + tc.type() + "]");
                    System.out.println("    arguments: [" + tc.arguments() + "]");
                }
            }

            if (gen.getMetadata() != null) {
                System.out.println("metadata: " + gen.getMetadata());
            }
        }

        System.out.println("\n========== 诊断结束 ==========\n");
    }
}
