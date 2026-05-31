package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    /**
     * 查询平均评分
     */
    @Select("SELECT AVG(rating) FROM review")
    Double selectAvgRating();

    /**
     * 根据商品ID查询平均评分
     */
    @Select("SELECT AVG(rating) FROM review WHERE goods_id = #{goodsId} AND status = 1")
    Double selectAvgRatingByGoodsId(@Param("goodsId") Long goodsId);

    /**
     * 根据商品ID查询评价数量
     */
    @Select("SELECT COUNT(*) FROM review WHERE goods_id = #{goodsId} AND status = 1")
    Integer selectCountByGoodsId(@Param("goodsId") Long goodsId);

    @Select("SELECT COUNT(*) FROM review WHERE user_id = #{userId} AND order_id = #{orderId} AND goods_id = #{goodsId}")
    Integer selectCountByUserIdAndOrderIdAndGoodsId(@Param("userId") Long userId, @Param("orderId") Long orderId, @Param("goodsId") Long goodsId);

    /**
     * 根据订单ID查询用户是否已评价过（任意商品）
     */
    @Select("SELECT COUNT(*) FROM review WHERE user_id = #{userId} AND order_id = #{orderId}")
    Integer selectCountByUserIdAndOrderId(@Param("userId") Long userId, @Param("orderId") Long orderId);

    /**
     * 根据商品ID查询好评数量（rating >= 4）
     */
    @Select("SELECT COUNT(*) FROM review WHERE goods_id = #{goodsId} AND status = 1 AND rating >= 4")
    Integer selectCountPositiveByGoodsId(@Param("goodsId") Long goodsId);
}
