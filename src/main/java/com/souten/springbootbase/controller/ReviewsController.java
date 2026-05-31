package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.ReviewService;
import com.souten.springbootbase.vo.request.ReviewReplyVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.ReviewVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 评价管理 Controller
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewsController {

    private static final Logger log = LoggerFactory.getLogger(ReviewsController.class);

    @Resource
    private ReviewService reviewService;

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('review:list')")
    public Result list(@RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) Integer rating,
                       @RequestParam(required = false) Integer status) {
        Page<ReviewVO> page = reviewService.getReviewList(pageNum, pageSize, rating, status);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('review:list')")
    public Result stats() {
        return Result.success(reviewService.getReviewStats());
    }

    @PostMapping("/{id}/reply")
    @PreAuthorize("hasAuthority('review:reply')")
    public Result reply(@PathVariable Long id,
                        @Valid @RequestBody ReviewReplyVO vo) {
        reviewService.replyReview(id, vo.getReply());
        log.info("回复评价: id={}", id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('review:delete')")
    public Result delete(@PathVariable Long id) {
        reviewService.deleteReview(id);
        log.info("删除评价: id={}", id);
        return Result.success();
    }
}
