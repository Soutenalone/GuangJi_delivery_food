package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.request.UserReviewVO;
import com.souten.springbootbase.vo.response.UserReviewResponseVO;

public interface UserReviewService {

    void submitReview(Long userId, UserReviewVO vo);

    Page<UserReviewResponseVO> getMyReviews(Long userId, Integer pageNum, Integer pageSize);

    boolean hasReviewedGoods(Long userId, Long goodsId);

    boolean hasReviewedGoodsInOrder(Long userId, Long orderId, Long goodsId);

    boolean hasReviewedOrder(Long userId, Long orderId);
}
