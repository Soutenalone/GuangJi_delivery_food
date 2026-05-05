package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.utils.JwtUtil;
import com.souten.springbootbase.vo.request.UserEditVO;
import com.souten.springbootbase.vo.request.UserLoginVO;
import com.souten.springbootbase.vo.request.UserRegisterVO;
import com.souten.springbootbase.vo.response.UserStatsVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    @Resource
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public Page<User> getUserList(Integer pageNum, Integer pageSize, String nickname, String phone, String memberLevel, Integer status) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(nickname)) {
            queryWrapper.like(User::getNickname, nickname);
        }
        if (StringUtils.hasText(phone)) {
            queryWrapper.like(User::getPhone, phone);
        }
        if (StringUtils.hasText(memberLevel)) {
            queryWrapper.eq(User::getMemberLevel, memberLevel);
        }
        if (status != null) {
            queryWrapper.eq(User::getStatus, status);
        }

        queryWrapper.orderByDesc(User::getCreateTime);

        return userMapper.selectPage(new Page<>(pageNum, pageSize), queryWrapper);
    }

    @Override
    public User getUserById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public UserStatsVO getUserStats() {
        UserStatsVO stats = new UserStatsVO();

        stats.setTotalCount(Math.toIntExact(userMapper.selectCount(new LambdaQueryWrapper<>())));

        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        LambdaQueryWrapper<User> newWrapper = new LambdaQueryWrapper<>();
        newWrapper.ge(User::getCreateTime, startOfMonth);
        stats.setNewThisMonth(Math.toIntExact(userMapper.selectCount(newWrapper)));

        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        LambdaQueryWrapper<User> activeWrapper = new LambdaQueryWrapper<>();
        activeWrapper.ge(User::getUpdateTime, thirtyDaysAgo);
        stats.setActiveCount(Math.toIntExact(userMapper.selectCount(activeWrapper)));

        return stats;
    }

    @Override
    public void editUser(UserEditVO vo) {
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, vo.getId());

        if (StringUtils.hasText(vo.getNickname())) {
            updateWrapper.set(User::getNickname, vo.getNickname());
        }
        if (StringUtils.hasText(vo.getEmail())) {
            updateWrapper.set(User::getEmail, vo.getEmail());
        }
        if (StringUtils.hasText(vo.getPhone())) {
            updateWrapper.set(User::getPhone, vo.getPhone());
        }
        if (StringUtils.hasText(vo.getMemberLevel())) {
            updateWrapper.set(User::getMemberLevel, vo.getMemberLevel());
        }

        userMapper.update(null, updateWrapper);
    }

    @Override
    public void editUser(User user) {
        userMapper.updateById(user);
    }

    @Override
    public void updateUserStatus(Long id, Integer status) {
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, id)
                .set(User::getStatus, status);
        userMapper.update(null, updateWrapper);
    }

    @Override
    public User login(UserLoginVO vo) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, vo.getPhone());
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        if (!passwordEncoder.matches(vo.getPassword(), user.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }

        // 生成token: audience=userId-role, sign=password (CLAUDE.md规范)
        String token = JwtUtil.createToken(user.getId() + "-USER", user.getPassword());
        user.setToken(token);

        log.info("用户登录: userId={}, phone={}", user.getId(), vo.getPhone());
        return user;
    }

    @Override
    public void register(UserRegisterVO vo) {
        // 检查手机号是否已注册
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, vo.getPhone());
        User existUser = userMapper.selectOne(queryWrapper);
        if (existUser != null) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }

        User user = new User();
        user.setPhone(vo.getPhone());
        user.setNickname(vo.getNickname());
        user.setPassword(passwordEncoder.encode(vo.getPassword()));
        user.setMemberLevel("NORMAL");
        user.setTotalAmount(java.math.BigDecimal.ZERO);
        user.setOrderCount(0);
        user.setStatus(1);
        userMapper.insert(user);

        log.info("用户注册: userId={}, phone={}, nickname={}", user.getId(), vo.getPhone(), vo.getNickname());
    }

    @Override
    public void addUser(User user) {
        // 检查手机号是否已注册
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, user.getPhone());
        User existUser = userMapper.selectOne(queryWrapper);
        if (existUser != null) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }

        if (user.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(passwordEncoder.encode("123456"));
        }
        if (user.getMemberLevel() == null) {
            user.setMemberLevel("NORMAL");
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        user.setTotalAmount(java.math.BigDecimal.ZERO);
        user.setOrderCount(0);
        userMapper.insert(user);

        log.info("管理员新增用户: userId={}, phone={}, nickname={}", user.getId(), user.getPhone(), user.getNickname());
    }
}
