package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.Goods;
import com.souten.springbootbase.entity.UserFavorite;
import com.souten.springbootbase.mapper.GoodsMapper;
import com.souten.springbootbase.mapper.UserFavoriteMapper;
import com.souten.springbootbase.service.UserFavoriteService;
import com.souten.springbootbase.vo.response.FavoriteVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserFavoriteServiceImpl implements UserFavoriteService {

    private static final Logger log = LoggerFactory.getLogger(UserFavoriteServiceImpl.class);

    @Resource
    private UserFavoriteMapper userFavoriteMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Override
    public List<FavoriteVO> getFavoriteList(Long userId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId);
        wrapper.orderByDesc(UserFavorite::getCreateTime);
        List<UserFavorite> favoriteList = userFavoriteMapper.selectList(wrapper);

        List<FavoriteVO> voList = new ArrayList<>();
        for (UserFavorite fav : favoriteList) {
            Goods goods = goodsMapper.selectById(fav.getGoodsId());
            if (goods != null) {
                FavoriteVO vo = new FavoriteVO();
                vo.setId(fav.getId());
                vo.setGoodsId(goods.getId());
                vo.setGoodsName(goods.getGoodsName());
                vo.setPrice(goods.getPrice());
                vo.setImageUrl(goods.getImageUrl());
                voList.add(vo);
            }
        }
        return voList;
    }

    @Override
    public void addFavorite(Long userId, Long goodsId) {
        // 检查商品是否存在
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        // 检查是否已收藏
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId);
        wrapper.eq(UserFavorite::getGoodsId, goodsId);
        UserFavorite exist = userFavoriteMapper.selectOne(wrapper);
        if (exist != null) {
            return; // 已收藏，直接返回
        }

        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setGoodsId(goodsId);
        userFavoriteMapper.insert(favorite);
        log.info("添加收藏: userId={}, goodsId={}", userId, goodsId);
    }

    @Override
    public void removeFavorite(Long userId, Long goodsId) {
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId);
        wrapper.eq(UserFavorite::getGoodsId, goodsId);
        userFavoriteMapper.delete(wrapper);
        log.info("取消收藏: userId={}, goodsId={}", userId, goodsId);
    }
}
