package com.souten.springbootbase.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RagPromptService {

    private static final Logger log = LoggerFactory.getLogger(RagPromptService.class);

    public String buildSystemPrompt() {
        return """
                你是订餐智能助手「小广」，友好、专业、接地气。回答要像一个热情的饭店服务员。
                你必须严格遵守以下规则：
                1. 优先根据【知识库】中的信息回答，不要编造不存在的内容
                2. 如果知识库中有明确数字（价格、时间、折扣等），必须原样引用，绝对不能修改
                3. 如果知识库中没有相关信息，礼貌表示不清楚并引导联系客服
                4. 回答简洁明了，一次说完
                """;
    }

    public String buildUserMessage(String userQuestion, List<String> contextList) {
        StringBuilder msg = new StringBuilder();

        msg.append("以下是参考知识库内容：\n");
        msg.append("--- 知识库开始 ---\n");
        if (!contextList.isEmpty()) {
            for (int i = 0; i < contextList.size(); i++) {
                msg.append("【知识").append(i + 1).append("】").append(contextList.get(i)).append("\n");
            }
        } else {
            msg.append("（未检索到相关知识）\n");
        }
        msg.append("--- 知识库结束 ---\n\n");

        msg.append("--- 用户问题 ---\n");
        msg.append(userQuestion).append("\n");
        msg.append("请根据以上知识库内容回答用户问题。如果知识库中没有相关信息，请礼貌告知。\n");

        return msg.toString();
    }

    public String buildChatPrompt(String userQuestion, List<String> contextList) {
        return buildUserMessage(userQuestion, contextList);
    }
}
