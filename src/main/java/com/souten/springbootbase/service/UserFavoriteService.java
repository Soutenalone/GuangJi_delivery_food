package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.response.FavoriteVO;

import java.util.List;

public interface UserFavoriteService {

    List<FavoriteVO> getFavoriteList(Long userId);

    void addFavorite(Long userId, Long goodsId);

    void removeFavorite(Long userId, Long goodsId);
}
