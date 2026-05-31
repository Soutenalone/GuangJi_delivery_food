package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.Review;
import com.souten.springbootbase.mapper.ReviewMapper;
import com.souten.springbootbase.service.UserReviewService;
import com.souten.springbootbase.vo.request.UserReviewVO;
import com.souten.springbootbase.vo.response.UserReviewResponseVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserReviewServiceImpl implements UserReviewService {

    private static final Logger log = LoggerFactory.getLogger(UserReviewServiceImpl.class);

    @Resource
    private ReviewMapper reviewMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReview(Long userId, UserReviewVO vo) {
        validateReviewVO(vo);

        checkDuplicateReview(userId, vo.getOrderId(), vo.getGoodsId());

        Review review = new Review();
        review.setUserId(userId);
        review.setOrderId(vo.getOrderId());
        review.setGoodsId(vo.getGoodsId());
        review.setGoodsName(vo.getGoodsName());
        review.setGoodsImage(vo.getGoodsImage());
        review.setRating(vo.getRating());
        review.setContent(vo.getContent());
        review.setImages(vo.getImages());
        review.setStatus(1);

        reviewMapper.insert(review);
        log.info("用户提交评价: userId={}, orderId={}, goodsId={}, rating={}", userId, vo.getOrderId(), vo.getGoodsId(), vo.getRating());
    }

    @Override
    public Page<UserReviewResponseVO> getMyReviews(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime);

        Page<Review> reviewPage = reviewMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<UserReviewResponseVO> voList = new ArrayList<>();
        for (Review review : reviewPage.getRecords()) {
            UserReviewResponseVO vo = new UserReviewResponseVO();
            vo.setId(review.getId());
            vo.setOrderId(review.getOrderId());
            vo.setGoodsId(review.getGoodsId());
            vo.setGoodsName(review.getGoodsName());
            vo.setGoodsImage(review.getGoodsImage());
            vo.setRating(review.getRating());
            vo.setContent(review.getContent());
            vo.setImages(review.getImages());
            vo.setReply(review.getReplyContent());
            vo.setReplyTime(review.getReplyTime());
            vo.setCreateTime(review.getCreateTime());
            voList.add(vo);
        }

        Page<UserReviewResponseVO> resultPage = new Page<>(pageNum, pageSize, reviewPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public boolean hasReviewedGoods(Long userId, Long goodsId) {
        LambdaQueryWrapper<Review> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Review::getUserId, userId)
                .eq(Review::getGoodsId, goodsId);
        return reviewMapper.selectCount(queryWrapper) > 0;
    }

    @Override
    public boolean hasReviewedGoodsInOrder(Long userId, Long orderId, Long goodsId) {
        return reviewMapper.selectCountByUserIdAndOrderIdAndGoodsId(userId, orderId, goodsId) > 0;
    }

    @Override
    public boolean hasReviewedOrder(Long userId, Long orderId) {
        return reviewMapper.selectCountByUserIdAndOrderId(userId, orderId) > 0;
    }

    private void validateReviewVO(UserReviewVO vo) {
        if (vo.getOrderId() == null) {
            throw new IllegalArgumentException("订单ID不能为空");
        }
        if (vo.getGoodsId() == null) {
            throw new IllegalArgumentException("商品ID不能为空");
        }
        if (vo.getRating() == null) {
            throw new IllegalArgumentException("评分不能为空");
        }
        if (vo.getRating() < 1 || vo.getRating() > 5) {
            throw new IllegalArgumentException("评分必须在1-5之间");
        }
        if (vo.getContent() != null && vo.getContent().length() > 500) {
            throw new IllegalArgumentException("评价内容不能超过500字");
        }
    }

    private void checkDuplicateReview(Long userId, Long orderId, Long goodsId) {
        long count = reviewMapper.selectCountByUserIdAndOrderIdAndGoodsId(userId, orderId, goodsId);
        if (count > 0) {
            throw new IllegalArgumentException("您已评价过该订单中的此商品");
        }
    }
}
