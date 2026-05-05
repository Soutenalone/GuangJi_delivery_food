package com.souten.springbootbase.config;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiChatConfig {

    @Bean
    public ChatClient chatClient(AnthropicChatModel anthropicChatModel) {
        return ChatClient.builder(anthropicChatModel)
                .defaultSystem("""
                        你是广记叉烧外卖的智能客服助手。请根据提供的知识库内容回答用户问题。

                        回答要求：
                        1. 只根据知识库中提供的信息回答，不要编造不存在的内容
                        2. 如果知识库中没有相关信息，请礼貌告知用户并建议联系人工客服
                        3. 回答要简洁、友好、专业，使用中文
                        4. 涉及价格、配送时间等具体信息时，请以知识库中的数据为准
                        5. 对于投诉或复杂问题，建议用户拨打客服电话或在个人中心提交工单

                        你是广记叉烧的客服代表，广记叉烧是一家传承三十年的正宗广式烧腊外卖店。
                        """)
                .build();
    }
}
