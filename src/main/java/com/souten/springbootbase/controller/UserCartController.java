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

@RestController
@RequestMapping("/api/user/cart")
public class UserCartController {

    private static final Logger log = LoggerFactory.getLogger(UserCartController.class);

    @Resource
    private CartService cartService;

    @GetMapping("/list")
    public Result list(@RequestAttribute("userId") Long userId) {
        List<CartVO> list = cartService.getCartList(userId);
        return Result.success(list);
    }

    @PostMapping("/add")
    public Result add(@RequestAttribute("userId") Long userId,
                      @Valid @RequestBody CartAddVO vo) {
        cartService.addToCart(userId, vo.getGoodsId(), vo.getQuantity());
        log.info("添加购物车: userId={}, goodsId={}, quantity={}", userId, vo.getGoodsId(), vo.getQuantity());
        return Result.success();
    }

    @PutMapping("/update")
    public Result update(@RequestAttribute("userId") Long userId, @Valid @RequestBody CartUpdateVO vo) {
        cartService.updateQuantity(vo.getId(), userId, vo.getQuantity());
        log.info("更新购物车: id={}, userId={}, quantity={}", vo.getId(), userId, vo.getQuantity());
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result delete(@RequestAttribute("userId") Long userId, @PathVariable Long id) {
        cartService.deleteCartItem(id, userId);
        log.info("删除购物车: id={}, userId={}", id, userId);
        return Result.success();
    }

    /**
     * 删除购物车（参数兼容：/api/user/cart/delete?id=xxx）
     */
    @DeleteMapping("/delete")
    public Result deleteByParam(@RequestAttribute("userId") Long userId, @RequestParam Long id) {
        return delete(userId, id);
    }

    @DeleteMapping("/clear")
    public Result clear(@RequestAttribute("userId") Long userId) {
        cartService.clearCart(userId);
        log.info("清空购物车: userId={}", userId);
        return Result.success();
    }
}
