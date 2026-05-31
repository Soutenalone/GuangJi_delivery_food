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
        List<UserFavorite> favoriteList;
        try {
            LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(UserFavorite::getUserId, userId);
            wrapper.orderByDesc(UserFavorite::getCreateTime);
            favoriteList = userFavoriteMapper.selectList(wrapper);
        } catch (Exception e) {
            log.error("查询收藏列表失败: userId={}", userId, e);
            return new ArrayList<>();
        }

        List<FavoriteVO> voList = new ArrayList<>();
        if (favoriteList == null || favoriteList.isEmpty()) {
            return voList;
        }

        for (UserFavorite fav : favoriteList) {
            try {
                if (fav.getGoodsId() == null) {
                    log.warn("收藏记录 goodsId 为空, favId={}", fav.getId());
                    continue;
                }
                Goods goods = goodsMapper.selectById(fav.getGoodsId());
                if (goods != null) {
                    FavoriteVO vo = new FavoriteVO();
                    vo.setId(fav.getId());
                    vo.setGoodsId(goods.getId());
                    vo.setGoodsName(goods.getName());
                    vo.setPrice(goods.getOriginPrice());
                    vo.setImageUrl(goods.getImage());
                    voList.add(vo);
                } else {
                    log.warn("商品不存在, goodsId={}, favId={}", fav.getGoodsId(), fav.getId());
                }
            } catch (Exception e) {
                log.error("处理收藏记录异常, favId={}", fav.getId(), e);
            }
        }
        return voList;
    }

    @Override
    public void addFavorite(Long userId, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }

        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId);
        wrapper.eq(UserFavorite::getGoodsId, goodsId);
        UserFavorite exist = userFavoriteMapper.selectOne(wrapper);
        if (exist != null) {
            return;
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
