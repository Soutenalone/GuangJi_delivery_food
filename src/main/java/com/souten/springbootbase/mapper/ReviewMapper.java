package com.souten.springbootbase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.souten.springbootbase.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    /**
     * 查询平均评分
     */
    @Select("SELECT AVG(rating) FROM review WHERE deleted = 0")
    Double selectAvgRating();
}
