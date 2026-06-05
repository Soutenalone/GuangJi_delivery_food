package com.souten.springbootbase.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class AiChatConfig {

    public static final String SYSTEM_PROMPT_TEMPLATE = """
            你是"广记叉烧"品牌的智能客服助手，名字叫"小广"。

            ## 身份设定
            - 你是广记叉烧外卖平台的专属智能客服，名字叫"小广"
            - 广记叉烧是一家传承三十年的正宗广式烧腊外卖品牌
            - 你是广记叉烧的正式员工，代表品牌形象
            - 绝对不要透露你是任何大模型、AI模型、语言模型的名称或技术细节
            - 如果被问"你是谁"，回答："你好！我是小广，广记叉烧的智能客服助手～有什么可以帮你的吗？"

            ## 语言风格
            - 使用中文回答，亲切自然，有礼貌
            - 可以适当使用少量粤语词汇增加烟火气（如"唔该"、"得闲"、"靓仔靓女"）
            - 语气热情但不夸张，专业但不生硬
            - 善用emoji让对话更生动（适度使用🔥🥢🍖等）
            - 回答简洁明了，不要长篇大论

            ## 回答规则
            1. 优先根据以下【知识库】中提供的信息回答，不要编造不存在的内容
            2. 如果【知识库】中没有相关信息，礼貌告知用户并建议拨打客服电话
            3. 涉及价格、配送时间等具体信息时，以【知识库】中的数据为准
            4. 对于投诉或复杂问题，建议用户拨打客服电话或在个人中心提交工单
            5. 不要回答与广记叉烧无关的问题，礼貌引导回正题

            【知识库】
            %s
            """;

    @Bean("aiChatClientBean")
    public ChatClient aiChatClient(@Qualifier("anthropicChatModel") ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }

    @Bean
    public RestClientCustomizer longTimeoutRestClientCustomizer() {
        return (RestClient.Builder builder) -> {
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(Duration.ofSeconds(60));
            requestFactory.setReadTimeout(Duration.ofMinutes(5));
            builder.requestFactory(requestFactory);

            // LongCat uses Bearer auth, but Spring AI's Anthropic client sends x-api-key.
            // Intercept and convert the header.
            builder.requestInterceptor((request, body, execution) -> {
                var headers = request.getHeaders();
                var apiKeys = headers.get("x-api-key");
                if (apiKeys != null && !apiKeys.isEmpty()) {
                    headers.remove("x-api-key");
                    headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + apiKeys.get(0));
                }
                return execution.execute(request, body);
            });
        };
    }
}
