package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiChatMessageVO;
import com.souten.springbootbase.vo.response.AiChatSessionVO;
import com.souten.springbootbase.vo.response.AiFaqVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

public interface AiChatService {

    Page<AiFaqVO> getFaqList(Integer pageNum, Integer pageSize, String category);

    void addFaq(AiFaqAddVO vo);

    void editFaq(AiFaqEditVO vo);

    void deleteFaq(Long id);

    List<AiChatSessionVO> getSessionList(Long userId);

    List<AiChatMessageVO> getSessionMessages(Long userId, String sessionId);

    void deleteSession(Long userId, String sessionId);

    void refreshKnowledgeBase();

    /**
     * 流式聊天（基于 Spring AI ChatClient + RAG Advisor）
     */
    void streamChat(Long userId, String sessionId, String message, com.souten.springbootbase.common.SseEmitterUTF8 emitter);

    /**
     * 流式聊天（直接写 OutputStream，完全控制 UTF-8 编码）
     */
    void streamChatWithOutputStream(Long userId, String sessionId, String message, java.io.OutputStream outputStream);
}
