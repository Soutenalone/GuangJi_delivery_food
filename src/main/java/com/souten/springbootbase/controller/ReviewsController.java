package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.ReviewService;
import com.souten.springbootbase.vo.request.ReviewReplyVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.ReviewVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    /**
     * 评价列表（分页+筛选）
     * 权限：ADMIN
     */
    @GetMapping("/list")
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

    /**
     * 评价统计
     * 权限：ADMIN
     */
    @GetMapping("/stats")
    public Result stats() {
        return Result.success(reviewService.getReviewStats());
    }

    /**
     * 回复评价
     * 权限：ADMIN
     */
    @PostMapping("/{id}/reply")
    public Result reply(@PathVariable Long id,
                        @Valid @RequestBody ReviewReplyVO vo) {
        reviewService.replyReview(id, vo.getReply());
        log.info("回复评价: id={}", id);
        return Result.success();
    }

    /**
     * 删除评价
     * 权限：ADMIN
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        reviewService.deleteReview(id);
        log.info("删除评价: id={}", id);
        return Result.success();
    }
}
