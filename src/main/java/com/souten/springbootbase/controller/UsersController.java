package com.souten.springbootbase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.vo.request.UserEditVO;
import com.souten.springbootbase.vo.request.UserStatusUpdateVO;
import com.souten.springbootbase.vo.response.PageVO;
import com.souten.springbootbase.vo.response.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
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

    /**
     * 用户列表（分页+筛选）
     * 权限：ADMIN
     */
    @GetMapping("/list")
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
                    BeanUtils.copyProperties(user, vo);
                    return vo;
                })
                .collect(Collectors.toList());
        pageVO.setList(voList);
        pageVO.setTotal(page.getTotal());
        return Result.success(pageVO);
    }

    /**
     * 用户详情
     * 权限：ADMIN
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        User user = userService.getUserById(id);
        if (user == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return Result.success(vo);
    }

    /**
     * 用户统计
     * 权限：ADMIN
     */
    @GetMapping("/stats")
    public Result stats() {
        return Result.success(userService.getUserStats());
    }

    /**
     * 新增用户
     * 权限：ADMIN
     */
    @PostMapping("/add")
    public Result add(@RequestBody User user) {
        userService.addUser(user);
        log.info("新增用户: nickname={}, phone={}", user.getNickname(), user.getPhone());
        return Result.success();
    }

    /**
     * 编辑用户
     * 权限：ADMIN
     */
    @PutMapping("/edit")
    public Result edit(@Valid @RequestBody UserEditVO vo) {
        userService.editUser(vo);
        log.info("编辑用户: id={}", vo.getId());
        return Result.success();
    }

    /**
     * 更新用户状态
     * 权限：ADMIN
     */
    @PostMapping("/{id}/status")
    public Result updateStatus(@PathVariable Long id,
                               @Valid @RequestBody UserStatusUpdateVO vo) {
        userService.updateUserStatus(id, vo.getStatus());
        log.info("更新用户状态: id={}, status={}", id, vo.getStatus());
        return Result.success();
    }
}
