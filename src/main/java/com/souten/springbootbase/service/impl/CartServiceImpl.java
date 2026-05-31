package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.Cart;
import com.souten.springbootbase.entity.Goods;
import com.souten.springbootbase.mapper.CartMapper;
import com.souten.springbootbase.mapper.GoodsMapper;
import com.souten.springbootbase.service.CartService;
import com.souten.springbootbase.vo.response.CartVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {

    private static final Logger log = LoggerFactory.getLogger(CartServiceImpl.class);

    @Resource
    private CartMapper cartMapper;

    @Resource
    private GoodsMapper goodsMapper;

    @Override
    public List<CartVO> getCartList(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<Cart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Cart::getUserId, userId);
        wrapper.orderByDesc(Cart::getAddTime);
        List<Cart> cartList = cartMapper.selectList(wrapper);

        List<CartVO> voList = new ArrayList<>();
        for (Cart cart : cartList) {
            CartVO vo = new CartVO();
            vo.setId(cart.getId());
            vo.setGoodsId(cart.getGoodsId());
            vo.setQuantity(cart.getQuantity());

            // 关联查询商品信息
            Goods goods = goodsMapper.selectById(cart.getGoodsId());
            if (goods != null) {
                vo.setGoodsName(goods.getName());
                vo.setPrice(goods.getOriginPrice());
                vo.setImageUrl(goods.getImage());
                vo.setSpec("标准");
            }
            voList.add(vo);
        }
        return voList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addToCart(Long userId, Long goodsId, Integer quantity) {
        if (userId == null || goodsId == null || quantity == null || quantity < 1) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        // 检查商品是否存在且上架
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (goods.getStatus() != 1) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }

        // 检查购物车是否已有该商品
        LambdaQueryWrapper<Cart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Cart::getUserId, userId);
        wrapper.eq(Cart::getGoodsId, goodsId);
        Cart existCart = cartMapper.selectOne(wrapper);

        if (existCart != null) {
            // 已存在则增加数量
            existCart.setQuantity(existCart.getQuantity() + quantity);
            cartMapper.updateById(existCart);
            log.info("更新购物车数量: userId={}, goodsId={}, quantity={}", userId, goodsId, existCart.getQuantity());
        } else {
            // 不存在则新增
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setGoodsId(goodsId);
            cart.setQuantity(quantity);
            cart.setSnapshotPrice(goods.getOriginPrice());
            cart.setSnapshotName(goods.getName());
            cart.setSnapshotImage(goods.getImage());
            cart.setChecked(1);
            cartMapper.insert(cart);
            log.info("新增购物车: userId={}, goodsId={}, quantity={}", userId, goodsId, quantity);
        }
    }

    @Override
    public void updateQuantity(Long id, Long userId, Integer quantity) {
        if (id == null || quantity == null || quantity < 1) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        Cart cart = cartMapper.selectById(id);
        if (cart == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!cart.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        cart.setQuantity(quantity);
        cartMapper.updateById(cart);
        log.info("更新购物车数量: id={}, userId={}, quantity={}", id, userId, quantity);
    }

    @Override
    public void deleteCartItem(Long id, Long userId) {
        if (id == null) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        Cart cart = cartMapper.selectById(id);
        if (cart == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        if (!cart.getUserId().equals(userId)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION);
        }
        cartMapper.deleteById(id);
        log.info("删除购物车: id={}, userId={}", id, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCart(Long userId) {
        if (userId == null) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        LambdaQueryWrapper<Cart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Cart::getUserId, userId);
        cartMapper.delete(wrapper);
        log.info("清空购物车: userId={}", userId);
    }
}
