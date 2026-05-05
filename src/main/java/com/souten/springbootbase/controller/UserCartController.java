package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.CartService;
import com.souten.springbootbase.vo.request.CartAddVO;
import com.souten.springbootbase.vo.request.CartUpdateVO;
import com.souten.springbootbase.vo.response.CartVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;

/**
 * 用户端购物车接口
 */
@RestController
@RequestMapping("/api/user/cart")
public class UserCartController {

    private static final Logger log = LoggerFactory.getLogger(UserCartController.class);

    @Resource
    private CartService cartService;

    /**
     * 获取购物车列表
     */
    @GetMapping("/list")
    public Result list(@RequestAttribute("userId") Integer userId) {
        List<CartVO> list = cartService.getCartList(userId.longValue());
        return Result.success(list);
    }

    /**
     * 添加到购物车
     */
    @PostMapping("/add")
    public Result add(@RequestAttribute("userId") Integer userId,
                      @Valid @RequestBody CartAddVO vo) {
        cartService.addToCart(userId.longValue(), vo.getGoodsId(), vo.getQuantity());
        log.info("添加购物车: userId={}, goodsId={}, quantity={}", userId, vo.getGoodsId(), vo.getQuantity());
        return Result.success();
    }

    /**
     * 更新购物车数量
     */
    @PutMapping("/update")
    public Result update(@Valid @RequestBody CartUpdateVO vo) {
        cartService.updateQuantity(vo.getId(), vo.getQuantity());
        log.info("更新购物车: id={}, quantity={}", vo.getId(), vo.getQuantity());
        return Result.success();
    }

    /**
     * 删除购物车商品
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        cartService.deleteCartItem(id);
        log.info("删除购物车: id={}", id);
        return Result.success();
    }

    /**
     * 清空购物车
     */
    @DeleteMapping("/clear")
    public Result clear(@RequestAttribute("userId") Integer userId) {
        cartService.clearCart(userId.longValue());
        log.info("清空购物车: userId={}", userId);
        return Result.success();
    }
}
