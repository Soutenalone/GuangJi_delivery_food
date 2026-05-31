package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.Review;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.ReviewMapper;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.ReviewService;
import com.souten.springbootbase.vo.response.ReviewStatsVO;
import com.souten.springbootbase.vo.response.ReviewVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewServiceImpl.class);

    @Resource
    private ReviewMapper reviewMapper;

    @Resource
    private UserMapper userMapper;

    @Override
    public Page<ReviewVO> getReviewList(Integer pageNum, Integer pageSize, Integer rating, Integer status) {
        LambdaQueryWrapper<Review> queryWrapper = new LambdaQueryWrapper<>();

        if (rating != null) {
            queryWrapper.eq(Review::getRating, rating);
        }
        if (status != null) {
            queryWrapper.eq(Review::getStatus, status);
        }

        queryWrapper.orderByDesc(Review::getCreateTime);

        Page<Review> reviewPage = reviewMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Long> userIds = reviewPage.getRecords().stream()
                .map(r -> r.getUserId().longValue())
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> userNameMap = new LinkedHashMap<>();
        Map<Long, String> userAvatarMap = new LinkedHashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            for (User user : users) {
                userNameMap.put(user.getId(), user.getNickname());
                userAvatarMap.put(user.getId(), user.getAvatar());
            }
        }

        List<ReviewVO> voList = new ArrayList<>();
        for (Review review : reviewPage.getRecords()) {
            ReviewVO vo = new ReviewVO();
            vo.setId(review.getId());
            vo.setUserId(review.getUserId());
            vo.setOrderId(review.getOrderId());
            vo.setGoodsId(review.getGoodsId());
            vo.setRating(review.getRating());
            vo.setContent(review.getContent());
            vo.setImages(review.getImages());
            vo.setReply(review.getReplyContent());
            vo.setReplyTime(review.getReplyTime());
            vo.setStatus(review.getStatus());
            vo.setCreateTime(review.getCreateTime());
            vo.setUserName(userNameMap.getOrDefault(review.getUserId(), ""));
            vo.setUserAvatar(userAvatarMap.getOrDefault(review.getUserId(), ""));
            voList.add(vo);
        }

        Page<ReviewVO> resultPage = new Page<>(pageNum, pageSize, reviewPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public ReviewStatsVO getReviewStats() {
        ReviewStatsVO stats = new ReviewStatsVO();

        Long total = reviewMapper.selectCount(new LambdaQueryWrapper<Review>());

        if (total == 0) {
            stats.setAvgRating(BigDecimal.ZERO);
            stats.setTotalCount(0);
            stats.setGoodRate("0%");
            stats.setPendingCount(0);
            return stats;
        }

        Long positiveCount = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>()
                        .ge(Review::getRating, 4));

        Long pendingCount = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getStatus, 0));

        Double avgRating = reviewMapper.selectAvgRating();

        BigDecimal goodRate = new BigDecimal(positiveCount)
                .multiply(new BigDecimal(100))
                .divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);

        stats.setAvgRating(avgRating != null ? new BigDecimal(avgRating).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        stats.setTotalCount(total.intValue());
        stats.setGoodRate(goodRate.stripTrailingZeros().toPlainString() + "%");
        stats.setPendingCount(pendingCount.intValue());

        log.info("评价统计: total={}, avgRating={}, goodRate={}", total, avgRating, goodRate);
        return stats;
    }

    @Override
    public void replyReview(Long id, String reply) {
        LambdaUpdateWrapper<Review> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Review::getId, id)
                .set(Review::getReplyContent, reply)
                .set(Review::getReplyTime, LocalDateTime.now());
        reviewMapper.update(null, updateWrapper);
        log.info("回复评价: id={}", id);
    }

    @Override
    public void deleteReview(Long id) {
        reviewMapper.deleteById(id);
        log.info("删除评价: id={}", id);
    }

    @Override
    public Page<ReviewVO> getReviewListByGoodsId(Long goodsId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Review> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Review::getGoodsId, goodsId)
                .eq(Review::getStatus, 1)
                .orderByDesc(Review::getCreateTime);

        Page<Review> reviewPage = reviewMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Long> userIds = reviewPage.getRecords().stream()
                .map(r -> r.getUserId().longValue())
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> userNameMap = new LinkedHashMap<>();
        Map<Long, String> userAvatarMap = new LinkedHashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            for (User user : users) {
                userNameMap.put(user.getId(), user.getNickname());
                userAvatarMap.put(user.getId(), user.getAvatar());
            }
        }

        List<ReviewVO> voList = new ArrayList<>();
        for (Review review : reviewPage.getRecords()) {
            ReviewVO vo = new ReviewVO();
            vo.setId(review.getId());
            vo.setUserId(review.getUserId());
            vo.setOrderId(review.getOrderId());
            vo.setGoodsId(review.getGoodsId());
            vo.setRating(review.getRating());
            vo.setContent(review.getContent());
            vo.setImages(review.getImages());
            vo.setReply(review.getReplyContent());
            vo.setReplyTime(review.getReplyTime());
            vo.setStatus(review.getStatus());
            vo.setCreateTime(review.getCreateTime());
            vo.setUserName(userNameMap.getOrDefault(review.getUserId(), ""));
            vo.setUserAvatar(userAvatarMap.getOrDefault(review.getUserId(), ""));
            voList.add(vo);
        }

        Page<ReviewVO> resultPage = new Page<>(pageNum, pageSize, reviewPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public Double getAvgRatingByGoodsId(Long goodsId) {
        return reviewMapper.selectAvgRatingByGoodsId(goodsId);
    }

    @Override
    public Integer getReviewCountByGoodsId(Long goodsId) {
        return reviewMapper.selectCountByGoodsId(goodsId);
    }

    @Override
    public Integer getPositiveCountByGoodsId(Long goodsId) {
        return reviewMapper.selectCountPositiveByGoodsId(goodsId);
    }
}
