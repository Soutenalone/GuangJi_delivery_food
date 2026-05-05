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

/**
 * 评价 Service 实现
 * 优化：使用 SQL COUNT 替代全表加载计算统计
 */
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
        queryWrapper.eq(Review::getDeleted, 0);

        if (rating != null) {
            queryWrapper.eq(Review::getRating, rating);
        }
        if (status != null) {
            queryWrapper.eq(Review::getStatus, status);
        }

        queryWrapper.orderByDesc(Review::getCreateTime);

        Page<Review> reviewPage = reviewMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);

        List<Long> userIds = reviewPage.getRecords().stream()
                .map(Review::getUserId)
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
            BeanUtils.copyProperties(review, vo);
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

        // 使用 SQL COUNT 替代全表加载
        Long total = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>().eq(Review::getDeleted, 0));

        if (total == 0) {
            stats.setAvgRating(BigDecimal.ZERO);
            stats.setTotalCount(0);
            stats.setPositiveRate(BigDecimal.ZERO);
            stats.setPendingReplyCount(0);
            return stats;
        }

        // 好评数（rating >= 4）
        Long positiveCount = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getDeleted, 0)
                        .ge(Review::getRating, 4));

        // 待回复数（reply 为空）
        Long pendingReplyCount = reviewMapper.selectCount(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getDeleted, 0)
                        .and(w -> w.isNull(Review::getReply).or().eq(Review::getReply, "")));

        // 平均评分
        Double avgRating = reviewMapper.selectAvgRating();

        BigDecimal positiveRate = new BigDecimal(positiveCount)
                .multiply(new BigDecimal(100))
                .divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);

        stats.setAvgRating(avgRating != null ? new BigDecimal(avgRating).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        stats.setTotalCount(total.intValue());
        stats.setPositiveRate(positiveRate);
        stats.setPendingReplyCount(pendingReplyCount.intValue());

        log.info("评价统计: total={}, avgRating={}, positiveRate={}", total, avgRating, positiveRate);
        return stats;
    }

    @Override
    public void replyReview(Long id, String reply) {
        LambdaUpdateWrapper<Review> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Review::getId, id)
                .set(Review::getReply, reply)
                .set(Review::getReplyTime, LocalDateTime.now());
        reviewMapper.update(null, updateWrapper);
        log.info("回复评价: id={}", id);
    }

    @Override
    public void deleteReview(Long id) {
        reviewMapper.deleteById(id);
        log.info("删除评价: id={}", id);
    }
}
