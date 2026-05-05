package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.response.CartVO;

import java.util.List;

public interface CartService {

    List<CartVO> getCartList(Long userId);

    void addToCart(Long userId, Long goodsId, Integer quantity);

    void updateQuantity(Long id, Integer quantity);

    void deleteCartItem(Long id);

    void clearCart(Long userId);
}
