package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.UserAddressService;
import com.souten.springbootbase.service.UserFavoriteService;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.vo.request.AddressCreateVO;
import com.souten.springbootbase.vo.request.UserInfoUpdateVO;
import com.souten.springbootbase.vo.request.UserLoginVO;
import com.souten.springbootbase.vo.request.UserRegisterVO;
import com.souten.springbootbase.vo.response.AddressVO;
import com.souten.springbootbase.vo.response.FavoriteVO;
import com.souten.springbootbase.vo.response.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;

/**
 * 用户端个人中心接口
 */
@RestController
@RequestMapping("/api/user")
public class UserProfileController {

    private static final Logger log = LoggerFactory.getLogger(UserProfileController.class);

    @Resource
    private UserService userService;

    @Resource
    private UserAddressService userAddressService;

    @Resource
    private UserFavoriteService userFavoriteService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result register(@Valid @RequestBody UserRegisterVO vo) {
        userService.register(vo);
        log.info("用户注册: phone={}, nickname={}", vo.getPhone(), vo.getNickname());
        return Result.success();
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result login(@Valid @RequestBody UserLoginVO vo) {
        var user = userService.login(vo);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("token", user.getToken());
        data.put("userInfo", user);
        log.info("用户登录: userId={}, phone={}", user.getId(), vo.getPhone());
        return Result.success(data);
    }

    /**
     * 获取用户信息
     */
    @GetMapping("/info")
    public Result info(@RequestAttribute("userId") Integer userId) {
        var user = userService.getUserById(userId.longValue());
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return Result.success(vo);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/info")
    public Result updateInfo(@RequestAttribute("userId") Integer userId,
                             @Valid @RequestBody UserInfoUpdateVO vo) {
        var user = userService.getUserById(userId.longValue());
        if (vo.getNickname() != null) user.setNickname(vo.getNickname());
        if (vo.getEmail() != null) user.setEmail(vo.getEmail());
        if (vo.getAvatar() != null) user.setAvatar(vo.getAvatar());
        userService.editUser(user);
        log.info("更新用户信息: userId={}", userId);
        return Result.success();
    }

    /**
     * 获取收货地址列表
     */
    @GetMapping("/address/list")
    public Result addressList(@RequestAttribute("userId") Integer userId) {
        List<AddressVO> list = userAddressService.getAddressList(userId.longValue());
        return Result.success(list);
    }

    /**
     * 新增收货地址
     */
    @PostMapping("/address/add")
    public Result addAddress(@RequestAttribute("userId") Integer userId,
                             @Valid @RequestBody AddressCreateVO vo) {
        userAddressService.addAddress(userId.longValue(), vo);
        log.info("新增地址: userId={}", userId);
        return Result.success();
    }

    /**
     * 更新收货地址
     */
    @PutMapping("/address/{id}")
    public Result updateAddress(@PathVariable Long id,
                                @Valid @RequestBody AddressCreateVO vo) {
        userAddressService.updateAddress(id, vo);
        log.info("更新地址: addressId={}", id);
        return Result.success();
    }

    /**
     * 删除收货地址
     */
    @DeleteMapping("/address/{id}")
    public Result deleteAddress(@PathVariable Long id) {
        userAddressService.deleteAddress(id);
        log.info("删除地址: addressId={}", id);
        return Result.success();
    }

    /**
     * 设置默认地址
     */
    @PutMapping("/address/{id}/default")
    public Result setDefaultAddress(@RequestAttribute("userId") Integer userId,
                                    @PathVariable Long id) {
        userAddressService.setDefaultAddress(userId.longValue(), id);
        log.info("设置默认地址: userId={}, addressId={}", userId, id);
        return Result.success();
    }

    /**
     * 获取收藏列表
     */
    @GetMapping("/favorite/list")
    public Result favoriteList(@RequestAttribute("userId") Integer userId) {
        List<FavoriteVO> list = userFavoriteService.getFavoriteList(userId.longValue());
        return Result.success(list);
    }

    /**
     * 添加收藏
     */
    @PostMapping("/favorite/{goodsId}")
    public Result addFavorite(@RequestAttribute("userId") Integer userId,
                              @PathVariable Long goodsId) {
        userFavoriteService.addFavorite(userId.longValue(), goodsId);
        log.info("添加收藏: userId={}, goodsId={}", userId, goodsId);
        return Result.success();
    }

    /**
     * 取消收藏
     */
    @DeleteMapping("/favorite/{goodsId}")
    public Result removeFavorite(@RequestAttribute("userId") Integer userId,
                                 @PathVariable Long goodsId) {
        userFavoriteService.removeFavorite(userId.longValue(), goodsId);
        log.info("取消收藏: userId={}, goodsId={}", userId, goodsId);
        return Result.success();
    }
}
