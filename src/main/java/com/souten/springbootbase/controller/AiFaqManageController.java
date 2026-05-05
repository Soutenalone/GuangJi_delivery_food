package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.AiChatService;
import com.souten.springbootbase.vo.request.AiFaqAddVO;
import com.souten.springbootbase.vo.request.AiFaqEditVO;
import com.souten.springbootbase.vo.response.AiFaqVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

/**
 * FAQ 管理 Controller
 */
@RestController
@RequestMapping("/api/ai/faq")
public class AiFaqManageController {

    private static final Logger log = LoggerFactory.getLogger(AiFaqManageController.class);

    @Resource
    private AiChatService aiChatService;

    /**
     * FAQ 分页列表
     */
    @GetMapping("/list")
    public Result<Page<AiFaqVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String category) {
        return Result.success(aiChatService.getFaqList(pageNum, pageSize, category));
    }

    /**
     * 新增 FAQ
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody AiFaqAddVO vo) {
        aiChatService.addFaq(vo);
        log.info("新增FAQ: question={}", vo.getQuestion());
        return Result.success();
    }

    /**
     * 编辑 FAQ
     */
    @PutMapping("/edit")
    public Result<Void> edit(@RequestBody AiFaqEditVO vo) {
        aiChatService.editFaq(vo);
        log.info("编辑FAQ: id={}", vo.getId());
        return Result.success();
    }

    /**
     * 删除 FAQ
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        aiChatService.deleteFaq(id);
        log.info("删除FAQ: id={}", id);
        return Result.success();
    }

    /**
     * 刷新知识库
     */
    @PostMapping("/knowledge/refresh")
    public Result<Void> refreshKnowledge() {
        aiChatService.refreshKnowledgeBase();
        log.info("手动刷新知识库");
        return Result.success();
    }
}
