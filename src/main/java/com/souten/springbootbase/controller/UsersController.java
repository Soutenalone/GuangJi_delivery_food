package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.OrdersMapper;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.vo.request.UserEditVO;
import com.souten.springbootbase.vo.request.UserStatusUpdateVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理 Controller
 */
@RestController
@RequestMapping("/api/users")
public class UsersController {

    private static final Logger log = LoggerFactory.getLogger(UsersController.class);

    @Resource
    private UserService userService;

    @Resource
    private OrdersMapper ordersMapper;

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('user:list')")
    public Result list(@RequestParam(defaultValue = "1") Integer pageNum,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) String nickname,
                       @RequestParam(required = false) String phone,
                       @RequestParam(required = false) String memberLevel,
                       @RequestParam(required = false) Integer status) {
        Page<User> page = userService.getUserList(pageNum, pageSize, nickname, phone, memberLevel, status);
        PageVO pageVO = new PageVO();
        List<UserVO> voList = page.getRecords().stream()
                .map(user -> {
                    UserVO vo = new UserVO();
                    vo.setId(user.getId());
                    vo.setNickname(user.getNickname());
                    vo.setPhone(user.getPhone());
                    vo.setAvatar(user.getAvatar());
                    vo.setBalance(user.getBalance());
                    vo.setStatus(user.getStatus());
                    vo.setCreateTime(user.getCreateTime());
                    vo.setTotalAmount(user.getBalance());
                    if (user.getVipLevel() != null) {
                        if (user.getVipLevel() >= 3) vo.setMemberLevel("gold");
                        else if (user.getVipLevel() >= 2) vo.setMemberLevel("silver");
                        else vo.setMemberLevel("normal");
                    } else {
                        vo.setMemberLevel("normal");
                    }
                    vo.setOrderCount(ordersMapper.countByUserId(user.getId()));
                    return vo;
                })
                .collect(Collectors.toList());
        pageVO.setList(voList);
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:list')")
    public Result detail(@PathVariable Long id) {
        User user = userService.getUserById(id);
        if (user == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setBalance(user.getBalance());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setTotalAmount(user.getBalance());
        if (user.getVipLevel() != null) {
            if (user.getVipLevel() >= 3) vo.setMemberLevel("gold");
            else if (user.getVipLevel() >= 2) vo.setMemberLevel("silver");
            else vo.setMemberLevel("normal");
        } else {
            vo.setMemberLevel("normal");
        }
        vo.setPassword(user.getPassword());
        vo.setOrderCount(ordersMapper.countByUserId(user.getId()));
        return Result.success(vo);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('user:list')")
    public Result stats() {
        return Result.success(userService.getUserStats());
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result add(@RequestBody User user) {
        userService.addUser(user);
        log.info("新增用户: nickname={}, phone={}", user.getNickname(), user.getPhone());
        return Result.success();
    }

    @PutMapping("/edit")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result edit(@Valid @RequestBody UserEditVO vo) {
        userService.editUser(vo);
        log.info("编辑用户: id={}", vo.getId());
        return Result.success();
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result updateStatus(@PathVariable Long id,
                               @Valid @RequestBody UserStatusUpdateVO vo) {
        userService.updateUserStatus(id, vo.getStatus());
        log.info("更新用户状态: id={}, status={}", id, vo.getStatus());
        return Result.success();
    }
}
