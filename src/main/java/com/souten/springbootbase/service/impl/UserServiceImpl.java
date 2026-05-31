package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.config.JwtSecurityConfig;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.util.EmailCodeSender;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    @Resource
    private UserMapper userMapper;

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private EmailCodeSender emailCodeSender;

    @Resource
    private JwtSecurityConfig jwtSecurityConfig;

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
        if (StringUtils.hasText(vo.getPhone())) {
            updateWrapper.set(User::getPhone, vo.getPhone());
        }
        if (StringUtils.hasText(vo.getPassword())) {
            updateWrapper.set(User::getPassword, passwordEncoder.encode(vo.getPassword()));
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
        queryWrapper.eq(User::getEmail, vo.getEmail());
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        if (!passwordEncoder.matches(vo.getPassword(), user.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }

        String token = jwtSecurityConfig.createToken(user.getId() + "-USER");
        user.setToken(token);

        log.info("用户登录: userId={}, email={}", user.getId(), vo.getEmail());
        return user;
    }

    @Override
    public void register(UserRegisterVO vo) {
        // 校验邮箱验证码
        boolean codeValid = emailCodeSender.verifyCode(vo.getEmail(), vo.getEmailCode());
        if (!codeValid) {
            log.warn("用户注册邮箱验证码校验失败: email={}", vo.getEmail());
            throw new CustomException(ResultCodeEnum.EMAIL_CODE_ERROR);
        }

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, vo.getPhone());
        User existUser = userMapper.selectOne(queryWrapper);
        if (existUser != null) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }

        User user = new User();
        user.setPhone(vo.getPhone());
        user.setEmail(vo.getEmail());
        user.setNickname(vo.getNickname());
        user.setPassword(passwordEncoder.encode(vo.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);

        log.info("用户注册: userId={}, phone={}, nickname={}", user.getId(), vo.getPhone(), vo.getNickname());
    }

    @Override
    public void addUser(User user) {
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
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userMapper.insert(user);

        log.info("管理员新增用户: userId={}, phone={}, nickname={}", user.getId(), user.getPhone(), user.getNickname());
    }

    @Override
    public boolean resetPassword(String email, String emailCode, String newPassword) {
        boolean codeValid = emailCodeSender.verifyCode(email, emailCode);
        if (!codeValid) {
            log.warn("忘记密码邮箱验证码校验失败: email={}", email);
            throw new CustomException(ResultCodeEnum.EMAIL_CODE_ERROR);
        }

        String encodedPassword = passwordEncoder.encode(newPassword);

        LambdaQueryWrapper<User> userQueryWrapper = new LambdaQueryWrapper<>();
        userQueryWrapper.eq(User::getEmail, email);
        User user = userMapper.selectOne(userQueryWrapper);
        if (user == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        LambdaUpdateWrapper<User> userUpdateWrapper = new LambdaUpdateWrapper<>();
        userUpdateWrapper.eq(User::getId, user.getId())
                .set(User::getPassword, encodedPassword);
        userMapper.update(null, userUpdateWrapper);

        LambdaQueryWrapper<Admin> adminQueryWrapper = new LambdaQueryWrapper<>();
        adminQueryWrapper.eq(Admin::getEmail, email);
        Admin admin = adminMapper.selectOne(adminQueryWrapper);
        if (admin != null) {
            LambdaUpdateWrapper<Admin> adminUpdateWrapper = new LambdaUpdateWrapper<>();
            adminUpdateWrapper.eq(Admin::getId, admin.getId())
                    .set(Admin::getPassword, encodedPassword);
            adminMapper.update(null, adminUpdateWrapper);
            log.info("同步更新管理员密码: adminId={}, email={}", admin.getId(), email);
        }

        log.info("用户重置密码成功: userId={}, email={}", user.getId(), email);
        return true;
    }

    @Override
    public void recharge(Long userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new CustomException(ResultCodeEnum.PARAM_ERROR);
        }
        User user = getUserById(userId);
        if (user == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, userId)
                .set(User::getBalance, (user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO).add(amount));
        userMapper.update(null, updateWrapper);
        log.info("用户充值: userId={}, amount={}", userId, amount);
    }
}
