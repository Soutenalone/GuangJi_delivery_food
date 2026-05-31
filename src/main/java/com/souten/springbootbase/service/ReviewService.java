package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.vo.response.ReviewStatsVO;
import com.souten.springbootbase.vo.response.ReviewVO;

public interface ReviewService {

    Page<ReviewVO> getReviewList(Integer pageNum, Integer pageSize, Integer rating, Integer status);

    ReviewStatsVO getReviewStats();

    void replyReview(Long id, String reply);

    void deleteReview(Long id);

    Page<ReviewVO> getReviewListByGoodsId(Long goodsId, Integer pageNum, Integer pageSize);

    Double getAvgRatingByGoodsId(Long goodsId);

    Integer getReviewCountByGoodsId(Long goodsId);

    Integer getPositiveCountByGoodsId(Long goodsId);
}
