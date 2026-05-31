package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.UserReviewService;
import com.souten.springbootbase.vo.request.UserReviewVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.UserReviewResponseVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 用户端评价 Controller
 */
@RestController
@RequestMapping("/api/user/reviews")
public class UserReviewController {

    private static final Logger log = LoggerFactory.getLogger(UserReviewController.class);

    @Resource
    private UserReviewService userReviewService;

    @PostMapping
    public Result submitReview(@RequestAttribute("userId") Long userId,
                                @Valid @RequestBody UserReviewVO vo) {
        userReviewService.submitReview(userId, vo);
        return Result.success();
    }

    /**
     * 提交评价（路径兼容：/api/user/review/submit）
     */
    @PostMapping("/submit")
    public Result submitReviewAlias(@RequestAttribute("userId") Long userId,
                                     @Valid @RequestBody UserReviewVO vo) {
        return submitReview(userId, vo);
    }

    @GetMapping("/my")
    public Result getMyReviews(@RequestAttribute("userId") Long userId,
                                @RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<UserReviewResponseVO> page = userReviewService.getMyReviews(userId, pageNum, pageSize);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    @GetMapping("/check")
    public Result checkReviewed(@RequestAttribute("userId") Long userId,
                                 @RequestParam Long goodsId) {
        boolean reviewed = userReviewService.hasReviewedGoods(userId, goodsId);
        return Result.success(reviewed);
    }

    @GetMapping("/check-order")
    public Result checkReviewedByOrder(@RequestAttribute("userId") Long userId,
                                        @RequestParam Long orderId,
                                        @RequestParam Long goodsId) {
        boolean reviewed = userReviewService.hasReviewedGoodsInOrder(userId, orderId, goodsId);
        return Result.success(reviewed);
    }
}
