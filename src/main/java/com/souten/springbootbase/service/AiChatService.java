package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiChatMessageVO;
import com.souten.springbootbase.vo.response.AiChatSessionVO;
import com.souten.springbootbase.vo.response.AiFaqVO;

import java.util.List;

public interface AiChatService {

    Page<AiFaqVO> getFaqList(Integer pageNum, Integer pageSize, String category);

    void addFaq(AiFaqAddVO vo);

    void editFaq(AiFaqEditVO vo);

    void deleteFaq(Long id);

    List<AiChatSessionVO> getSessionList(Long userId);

    List<AiChatMessageVO> getSessionMessages(String sessionId);

    void deleteSession(String sessionId);

    void refreshKnowledgeBase();
}
