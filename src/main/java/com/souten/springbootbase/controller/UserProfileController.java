package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.service.ImageUploadService;
import com.souten.springbootbase.service.UserAddressService;
import com.souten.springbootbase.service.UserFavoriteService;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.utils.FileUploadValidator;
import com.souten.springbootbase.vo.request.AddressCreateVO;
import com.souten.springbootbase.vo.request.UserInfoUpdateVO;
import com.souten.springbootbase.vo.request.UserLoginVO;
import com.souten.springbootbase.vo.request.UserRegisterVO;
import com.souten.springbootbase.vo.response.AddressVO;
import com.souten.springbootbase.vo.response.FavoriteVO;
import com.souten.springbootbase.vo.response.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    @Resource
    private ImageUploadService imageUploadService;

    @PostMapping("/register")
    public Result register(@Valid @RequestBody UserRegisterVO vo) {
        userService.register(vo);
        log.info("用户注册: phone={}, nickname={}", vo.getPhone(), vo.getNickname());
        return Result.success();
    }

    @PostMapping("/login")
    public Result login(@Valid @RequestBody UserLoginVO vo) {
        var user = userService.login(vo);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("token", user.getToken());
        data.put("userInfo", user);
        log.info("用户登录: userId={}, email={}", user.getId(), vo.getEmail());
        return Result.success(data);
    }   

    @GetMapping("/info")
    public Result info(@RequestAttribute("userId") Long userId) {
        User user = userService.getUserById(userId);
        if (user == null) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setBalance(user.getBalance());
        if (user.getVipLevel() != null && user.getVipLevel() >= 3) vo.setMemberLevel("GOLD");
        else if (user.getVipLevel() != null && user.getVipLevel() >= 2) vo.setMemberLevel("SILVER");
        else vo.setMemberLevel("NORMAL");
        return Result.success(vo);
    }

    @PutMapping("/info")
    public Result updateInfo(@RequestAttribute("userId") Long userId,
                             @Valid @RequestBody UserInfoUpdateVO vo) {
        User user = userService.getUserById(userId);
        if (vo.getNickname() != null) user.setNickname(vo.getNickname());
        if (vo.getAvatar() != null) user.setAvatar(vo.getAvatar());
        userService.editUser(user);
        log.info("更新用户信息: userId={}", userId);
        return Result.success();
    }

    @GetMapping("/address/list")
    public Result addressList(@RequestAttribute("userId") Long userId) {
        List<AddressVO> list = userAddressService.getAddressList(userId);
        return Result.success(list);
    }

    @PostMapping("/address/add")
    public Result addAddress(@RequestAttribute("userId") Long userId,
                             @Valid @RequestBody AddressCreateVO vo) {
        userAddressService.addAddress(userId, vo);
        log.info("新增地址: userId={}", userId);
        return Result.success();
    }

    @PutMapping("/address/{id}")
    public Result updateAddress(@RequestAttribute("userId") Long userId,
                                @PathVariable Long id,
                                @Valid @RequestBody AddressCreateVO vo) {
        userAddressService.updateAddress(id, userId, vo);
        log.info("更新地址: addressId={}, userId={}", id, userId);
        return Result.success();
    }

    /**
     * 更新地址（路径兼容：/api/user/address/update?id=xxx）
     */
    @PutMapping("/address/update")
    public Result updateAddressByParam(@RequestAttribute("userId") Long userId,
                                       @RequestParam Long id,
                                       @Valid @RequestBody AddressCreateVO vo) {
        return updateAddress(userId, id, vo);
    }

    @DeleteMapping("/address/{id}")
    public Result deleteAddress(@RequestAttribute("userId") Long userId,
                                @PathVariable Long id) {
        userAddressService.deleteAddress(id, userId);
        log.info("删除地址: addressId={}, userId={}", id, userId);
        return Result.success();
    }

    /**
     * 删除地址（路径兼容：/api/user/address/delete?id=xxx）
     */
    @DeleteMapping("/address/delete")
    public Result deleteAddressByParam(@RequestAttribute("userId") Long userId,
                                       @RequestParam Long id) {
        return deleteAddress(userId, id);
    }

    @PutMapping("/address/{id}/default")
    public Result setDefaultAddress(@RequestAttribute("userId") Long userId,
                                    @PathVariable Long id) {
        userAddressService.setDefaultAddress(userId, id);
        log.info("设置默认地址: userId={}, addressId={}", userId, id);
        return Result.success();
    }

    /**
     * 设置默认地址（路径兼容：/api/user/address/default?id=xxx）
     */
    @PutMapping("/address/default")
    public Result setDefaultAddressByParam(@RequestAttribute("userId") Long userId,
                                           @RequestParam Long id) {
        return setDefaultAddress(userId, id);
    }

    @GetMapping("/favorite/list")
    public Result favoriteList(@RequestAttribute("userId") Long userId) {
        List<FavoriteVO> list = userFavoriteService.getFavoriteList(userId);
        return Result.success(list);
    }

    @PostMapping("/favorite/{goodsId}")
    public Result addFavorite(@RequestAttribute("userId") Long userId,
                              @PathVariable Long goodsId) {
        userFavoriteService.addFavorite(userId, goodsId);
        log.info("添加收藏: userId={}, goodsId={}", userId, goodsId);
        return Result.success();
    }

    /**
     * 添加收藏（参数兼容：/api/user/favorite/add?goodsId=xxx）
     */
    @PostMapping("/favorite/add")
    public Result addFavoriteByParam(@RequestAttribute("userId") Long userId,
                                     @RequestParam Long goodsId) {
        return addFavorite(userId, goodsId);
    }

    @DeleteMapping("/favorite/{goodsId}")
    public Result removeFavorite(@RequestAttribute("userId") Long userId,
                                 @PathVariable Long goodsId) {
        userFavoriteService.removeFavorite(userId, goodsId);
        log.info("取消收藏: userId={}, goodsId={}", userId, goodsId);
        return Result.success();
    }

    /**
     * 取消收藏（参数兼容：/api/user/favorite/remove?goodsId=xxx）
     */
    @DeleteMapping("/favorite/remove")
    public Result removeFavoriteByParam(@RequestAttribute("userId") Long userId,
                                        @RequestParam Long goodsId) {
        return removeFavorite(userId, goodsId);
    }

    /**
     * 钱包充值（路径别名：/api/user/wallet/recharge）
     */
    @PostMapping("/wallet/recharge")
    public Result rechargeWallet(@RequestAttribute("userId") Long userId,
                                  @RequestBody java.util.Map<String, Object> params) {
        Object amountObj = params.get("amount");
        if (amountObj == null) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountObj.toString());
        } catch (NumberFormatException e) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(new BigDecimal("10000")) > 0) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        userService.recharge(userId, amount);
        log.info("用户充值(wallet路径): userId={}, amount={}", userId, amount);
        return Result.success();
    }

    @PostMapping("/recharge")
    public Result recharge(@RequestAttribute("userId") Long userId,
                           @RequestBody java.util.Map<String, Object> params) {
        Object amountObj = params.get("amount");
        if (amountObj == null) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountObj.toString());
        } catch (NumberFormatException e) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.compareTo(new BigDecimal("10000")) > 0) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        userService.recharge(userId, amount);
        log.info("用户充值: userId={}, amount={}", userId, amount);
        return Result.success();
    }

    /**
     * 头像上传（路径别名：/api/user/avatar）
     */
    @PostMapping("/avatar")
    public Result uploadAvatarAlias(@RequestAttribute("userId") Long userId,
                                     @RequestParam("file") MultipartFile file) throws IOException {
        return uploadAvatar(userId, file);
    }

    @PostMapping("/avatar/upload")
    public Result uploadAvatar(@RequestAttribute("userId") Long userId,
                               @RequestParam("file") MultipartFile file) throws IOException {
        FileUploadValidator.validateImage(file);
        User user = userService.getUserById(userId);
        String oldAvatarUrl = user != null ? user.getAvatar() : null;
        String avatarUrl = imageUploadService.uploadAvatar(userId, oldAvatarUrl, file);
        user.setAvatar(avatarUrl);
        userService.editUser(user);
        Map<String, String> data = new HashMap<>();
        data.put("avatarUrl", avatarUrl);
        log.info("用户上传头像: userId={}, url={}", userId, avatarUrl);
        return Result.success(data);
    }

    @PutMapping("/avatar")
    public Result updateAvatar(@RequestAttribute("userId") Long userId,
                               @RequestBody Map<String, String> params) {
        String avatarUrl = params.get("avatarUrl");
        if (avatarUrl == null || avatarUrl.trim().isEmpty()) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        User user = userService.getUserById(userId);
        user.setAvatar(avatarUrl);
        userService.editUser(user);
        Map<String, String> data = new HashMap<>();
        data.put("avatarUrl", avatarUrl);
        log.info("用户修改头像: userId={}, url={}", userId, avatarUrl);
        return Result.success(data);
    }
}
