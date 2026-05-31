package com.souten.springbootbase.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RAG Prompt 构建服务测试")
class RagPromptServiceTest {

    private RagPromptService service;

    @BeforeEach
    void setUp() {
        service = new RagPromptService();
    }

    @Test
    @DisplayName("buildSystemPrompt 包含角色设定和规则")
    void testBuildSystemPrompt() {
        String prompt = service.buildSystemPrompt();
        assertNotNull(prompt);
        assertTrue(prompt.contains("小广"));
        assertTrue(prompt.contains("知识库"));
    }

    @Test
    @DisplayName("buildUserMessage 包含知识和用户问题")
    void testBuildUserMessageWithContext() {
        String userQuestion = "蜜汁叉烧多少钱？";
        List<String> context = List.of("菜品名称：蜜汁叉烧\n描述：精选五花肉");

        String msg = service.buildUserMessage(userQuestion, context);

        assertNotNull(msg);
        assertTrue(msg.contains("参考知识库内容"));
        assertTrue(msg.contains("蜜汁叉烧多少钱？"));
        assertTrue(msg.contains("菜品名称：蜜汁叉烧"));
    }

    @Test
    @DisplayName("buildUserMessage 无知识时显示空提示")
    void testBuildUserMessageWithoutContext() {
        String msg = service.buildUserMessage("测试问题", List.of());
        assertNotNull(msg);
        assertTrue(msg.contains("无相关知识"));
        assertTrue(msg.contains("测试问题"));
    }

    @Test
    @DisplayName("buildChatPrompt 调用 buildUserMessage")
    void testBuildChatPrompt() {
        String prompt = service.buildChatPrompt("叉烧包多少钱", List.of("知识1"));
        assertNotNull(prompt);
        assertTrue(prompt.contains("叉烧包多少钱"));
        assertTrue(prompt.contains("知识1"));
    }
}
