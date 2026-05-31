package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.service.ReviewService;
import com.souten.springbootbase.service.UserReviewService;
import com.souten.springbootbase.vo.request.UserReviewVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.ReviewVO;
import com.souten.springbootbase.vo.response.UserReviewResponseVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.HashMap;

/**
 * 用户端评价 Controller（前端精确路径匹配）
 * 路径前缀：/api/user/review
 */
@RestController
@RequestMapping("/api/user/review")
public class UserReviewFrontendController {

    private static final Logger log = LoggerFactory.getLogger(UserReviewFrontendController.class);

    @Resource
    private UserReviewService userReviewService;

    @Resource
    private ReviewService reviewService;

    /**
     * 检查用户是否已评价某商品（含订单维度）
     * 参数：goodsId, orderId
     */
    @GetMapping("/check")
    public Result checkReviewByGoodsAndOrder(@RequestAttribute("userId") Long userId,
                                              @RequestParam Long goodsId,
                                              @RequestParam Long orderId) {
        boolean reviewed = userReviewService.hasReviewedGoodsInOrder(userId, orderId, goodsId);
        log.info("检查用户是否已评价商品: userId={}, goodsId={}, orderId={}, reviewed={}", userId, goodsId, orderId, reviewed);
        return Result.success(reviewed);
    }

    /**
     * 按订单检查是否可评价（返回该订单中用户是否已评价过）
     * 参数：orderId
     */
    @GetMapping("/checkByOrder")
    public Result checkByOrder(@RequestAttribute("userId") Long userId,
                                @RequestParam Long orderId) {
        boolean reviewed = userReviewService.hasReviewedOrder(userId, orderId);
        log.info("按订单检查是否可评价: userId={}, orderId={}, reviewed={}", userId, orderId, reviewed);
        return Result.success(reviewed);
    }

    /**
     * 获取商品评价列表
     * 参数：pageNum, pageSize
     */
    @GetMapping("/goods/{id}")
    public Result getGoodsReviews(@PathVariable Long id,
                                   @RequestParam(defaultValue = "1") Integer pageNum,
                                   @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<ReviewVO> page = reviewService.getReviewListByGoodsId(id, pageNum, pageSize);
        PageVO pageVO = new PageVO();
        pageVO.setList(page.getRecords());
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 获取商品评价统计（平均分/总数/好评率）
     */
    @GetMapping("/stats/{id}")
    public Result getGoodsReviewStats(@PathVariable Long id) {
        Double avgRating = reviewService.getAvgRatingByGoodsId(id);
        Integer reviewCount = reviewService.getReviewCountByGoodsId(id);
        Integer positiveCount = reviewService.getPositiveCountByGoodsId(id);

        String goodRate;
        if (reviewCount != null && reviewCount > 0) {
            BigDecimal rate = new BigDecimal(positiveCount != null ? positiveCount : 0)
                    .multiply(new BigDecimal(100))
                    .divide(new BigDecimal(reviewCount), 0, RoundingMode.HALF_UP);
            goodRate = rate.toPlainString() + "%";
        } else {
            goodRate = "0%";
        }

        log.info("获取商品评价统计: goodsId={}, avgRating={}, reviewCount={}, goodRate={}", id, avgRating, reviewCount, goodRate);
        return Result.success(Map.of(
                "avgRating", avgRating != null ? avgRating : 0,
                "reviewCount", reviewCount != null ? reviewCount : 0,
                "goodRate", goodRate
        ));
    }

    /**
     * 提交评价
     * 路径：POST /api/user/reviews
     * 需要登录（从 token 获取 userId）
     */
    @PostMapping("/reviews")
    public Result submitReview(@RequestAttribute("userId") Long userId,
                                @Valid @RequestBody UserReviewVO vo) {
        try {
            userReviewService.submitReview(userId, vo);
            log.info("用户提交评价成功: userId={}, orderId={}, goodsId={}, rating={}", userId, vo.getOrderId(), vo.getGoodsId(), vo.getRating());
            return Result.success();
        } catch (IllegalArgumentException e) {
            log.warn("提交评价参数错误: userId={}, error={}", userId, e.getMessage());
            throw new CustomException(ResultCodeEnum.PARAM_ERROR.getCode(), e.getMessage());
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("提交评价失败: userId={}, error={}", userId, e.getMessage(), e);
            throw new CustomException(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 我的评价列表
     * 路径：GET /api/user/reviews/my
     * 需要登录（从 token 获取 userId）
     */
    @GetMapping("/reviews/my")
    public Result getMyReviews(@RequestAttribute("userId") Long userId,
                                @RequestParam(defaultValue = "1") Integer pageNum,
                                @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<UserReviewResponseVO> page = userReviewService.getMyReviews(userId, pageNum, pageSize);
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        log.info("获取我的评价列表: userId={}, pageNum={}, pageSize={}, total={}", userId, pageNum, pageSize, page.getTotal());
        return Result.success(result);
    }
}
