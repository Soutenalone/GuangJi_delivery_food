package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.config.JwtSecurityConfig;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.Role;
import com.souten.springbootbase.entity.RolePermission;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.RoleMapper;
import com.souten.springbootbase.mapper.RolePermissionMapper;
import com.souten.springbootbase.mapper.UserMapper;
import com.souten.springbootbase.service.AdminService;
import com.souten.springbootbase.service.CaptchaService;
import com.souten.springbootbase.util.EmailCodeSender;
import com.souten.springbootbase.vo.request.UnifiedLoginVO;
import com.souten.springbootbase.vo.request.UnifiedRegisterVO;
import com.souten.springbootbase.vo.response.RoleVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private RolePermissionMapper rolePermissionMapper;

    @Resource
    private CaptchaService captchaService;

    @Resource
    private JwtSecurityConfig jwtSecurityConfig;

    @Resource
    private EmailCodeSender emailCodeSender;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Random random = new Random();

    private static final Map<String, String> MODULE_MENU_MAP = new LinkedHashMap<>();
    static {
        MODULE_MENU_MAP.put("dashboard", "控制台");
        MODULE_MENU_MAP.put("goods", "商品管理");
        MODULE_MENU_MAP.put("order", "订单管理");
        MODULE_MENU_MAP.put("user", "用户管理");
        MODULE_MENU_MAP.put("review", "评价管理");
        MODULE_MENU_MAP.put("ai", "AI 客服");
        MODULE_MENU_MAP.put("system", "权限管理");
    }

    @Override
    public Map<String, Object> login(String username, String password, String roleKey, String captchaId, String captcha) {
        // if (!captchaService.validate(captchaId, captcha)) {
        //     throw new CustomException(ResultCodeEnum.CAPTCHA_ERROR);
        // }

        LambdaQueryWrapper<Admin> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Admin::getUsername, username);
        Admin admin = adminMapper.selectOne(queryWrapper);

        if (admin == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        if (!passwordEncoder.matches(password, admin.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }

        // 自动从账号推断角色
        Role role = roleMapper.selectById(admin.getRoleId());
        String actualRoleKey = role != null ? role.getRoleKey() : "ADMIN";

        // 如果前端传了角色但不匹配，返回错误
        if (roleKey != null && !roleKey.isEmpty() && !roleKey.equals(actualRoleKey)) {
            log.warn("角色不匹配: username={}, 传入={}, 实际={}", username, roleKey, actualRoleKey);
        }

        List<String> permissions = getRolePermissions(admin.getRoleId().longValue());
        String permStr = permissions != null && !permissions.isEmpty()
                ? String.join(",", permissions) : "";
        String tokenData = admin.getId().toString() + "-" + actualRoleKey + "-" + permStr;
        String token = jwtSecurityConfig.createToken(tokenData);
        admin.setToken(token);

        List<Map<String, String>> menus = buildMenus(permissions);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("permissions", permissions);
        result.put("menus", menus);
        result.put("adminInfo", buildAdminInfo(admin, actualRoleKey));

        log.info("管理员登录成功: username={}, role={}, permissions={}", username, actualRoleKey, permissions.size());
        return result;
    }

    @Override
    public Map<String, Object> unifiedLogin(UnifiedLoginVO vo) {
        // 验证图形验证码
        // if (!captchaService.validate(vo.getCaptchaId(), vo.getCaptcha())) {
        //     throw new CustomException(ResultCodeEnum.CAPTCHA_ERROR);
        // }

        // 先查找是否是管理员
        LambdaQueryWrapper<Admin> adminQuery = new LambdaQueryWrapper<>();
        adminQuery.eq(Admin::getEmail, vo.getEmail());
        Admin admin = adminMapper.selectOne(adminQuery);

        // 查找是否是普通用户
        LambdaQueryWrapper<User> userQuery = new LambdaQueryWrapper<>();
        userQuery.eq(User::getEmail, vo.getEmail());
        User user = userMapper.selectOne(userQuery);

        // 判断登录类型
        String loginType = vo.getLoginType();
        
        // 如果用户选择登录管理端，优先检查管理员身份
        if ("admin".equals(loginType)) {
            if (admin == null) {
                throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
            }
            if (!passwordEncoder.matches(vo.getPassword(), admin.getPassword())) {
                throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
            }

            Role role = roleMapper.selectById(admin.getRoleId());
            String actualRoleKey = role != null ? role.getRoleKey() : "ADMIN";

            List<String> permissions = getRolePermissions(admin.getRoleId().longValue());
            String permStr = permissions != null && !permissions.isEmpty()
                    ? String.join(",", permissions) : "";
            String tokenData = admin.getId().toString() + "-" + actualRoleKey + "-" + permStr;
            String token = jwtSecurityConfig.createToken(tokenData);

            Map<String, Object> result = new HashMap<>();
            result.put("token", token);
            result.put("permissions", permissions);
            result.put("menus", buildMenus(permissions));
            result.put("userInfo", buildAdminInfo(admin, actualRoleKey));
            result.put("type", "admin");

            log.info("管理员统一登录成功: email={}, role={}", vo.getEmail(), actualRoleKey);
            return result;
        }

        // 默认或用户端登录
        // 如果用户不存在但管理员存在，返回管理员登录响应
        if (user == null) {
            if (admin != null) {
                if (!passwordEncoder.matches(vo.getPassword(), admin.getPassword())) {
                    throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
                }
                Role role = roleMapper.selectById(admin.getRoleId());
                String actualRoleKey = role != null ? role.getRoleKey() : "GUEST_ADMIN";
                List<String> permissions = getRolePermissions(admin.getRoleId().longValue());
                String permStr = permissions != null && !permissions.isEmpty() ? String.join(",", permissions) : "";
                String tokenData = admin.getId().toString() + "-" + actualRoleKey + "-" + permStr;
                String token = jwtSecurityConfig.createToken(tokenData);
                
                Map<String, Object> result = new HashMap<>();
                result.put("token", token);
                result.put("permissions", permissions);
                result.put("menus", buildMenus(permissions));
                result.put("userInfo", buildAdminInfo(admin, actualRoleKey));
                result.put("type", "admin");
                
                log.info("用户端登录，但邮箱对应的是管理员: email={}, role={}", vo.getEmail(), actualRoleKey);
                return result;
            }
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        if (!passwordEncoder.matches(vo.getPassword(), user.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }

        // 检查用户是否同时也是访客管理员
        boolean hasAdminAccess = admin != null;

        String token = jwtSecurityConfig.createToken(user.getId().toString() + "-USER");

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userInfo", buildUserInfo(user));
        result.put("type", "user");
        result.put("hasAdminAccess", hasAdminAccess);

        // 如果用户同时有管理员身份，返回管理员信息
        if (hasAdminAccess) {
            Role adminRole = roleMapper.selectById(admin.getRoleId());
            String adminRoleKey = adminRole != null ? adminRole.getRoleKey() : "GUEST_ADMIN";
            result.put("adminInfo", buildAdminInfo(admin, adminRoleKey));
        }

        log.info("用户统一登录成功: email={}, hasAdminAccess={}", vo.getEmail(), hasAdminAccess);
        return result;
    }

    @Override
    public Map<String, Object> unifiedRegister(UnifiedRegisterVO vo) {
        // 验证邮箱验证码
        boolean codeValid = emailCodeSender.verifyCode(vo.getEmail(), vo.getEmailCode());
        if (!codeValid) {
            log.warn("统一注册邮箱验证码校验失败: email={}", vo.getEmail());
            throw new CustomException(ResultCodeEnum.EMAIL_CODE_ERROR);
        }

        // 检查邮箱是否已被注册（用户表）
        LambdaQueryWrapper<User> userQuery = new LambdaQueryWrapper<>();
        userQuery.eq(User::getEmail, vo.getEmail());
        if (userMapper.selectCount(userQuery) > 0) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }

        // 检查邮箱是否已被注册（管理员表）
        LambdaQueryWrapper<Admin> adminQuery = new LambdaQueryWrapper<>();
        adminQuery.eq(Admin::getEmail, vo.getEmail());
        if (adminMapper.selectCount(adminQuery) > 0) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }

        // 查找访客角色
        LambdaQueryWrapper<Role> roleQuery = new LambdaQueryWrapper<>();
        roleQuery.eq(Role::getRoleKey, "GUEST_ADMIN");
        Role guestRole = roleMapper.selectOne(roleQuery);

        // 生成随机用户名
        String username = "user_" + UUID.randomUUID().toString().substring(0, 8);

        // 同时创建用户和管理员账号（访客角色）
        // 1. 创建用户
        User user = new User();
        user.setUsername(username);
        user.setEmail(vo.getEmail());
        user.setPassword(passwordEncoder.encode(vo.getPassword()));
        user.setNickname(vo.getNickname() != null ? vo.getNickname() : "用户" + random.nextInt(10000));
        user.setPhone(vo.getPhone());
        user.setStatus(1);
        userMapper.insert(user);

        // 2. 如果存在访客角色，创建管理员账号
        Admin createdAdmin = null;
        if (guestRole != null) {
            Admin admin = new Admin();
            admin.setUsername(username);
            admin.setEmail(vo.getEmail());
            admin.setPassword(passwordEncoder.encode(vo.getPassword()));
            admin.setNickname(vo.getNickname() != null ? vo.getNickname() : "访客用户");
            admin.setPhone(vo.getPhone());
            admin.setRoleId(guestRole.getId().intValue());
            admin.setStatus(1);
            adminMapper.insert(admin);
            createdAdmin = admin;
            log.info("统一注册成功 - 创建访客管理员: email={}, username={}", vo.getEmail(), username);
        }

        // 自动登录
        String token = jwtSecurityConfig.createToken(user.getId().toString() + "-USER");

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userInfo", buildUserInfo(user));
        result.put("type", "user");
        
        // 如果创建了管理员账号，同时返回管理员信息
        if (createdAdmin != null) {
            Role adminRole = roleMapper.selectById(createdAdmin.getRoleId());
            String adminRoleKey = adminRole != null ? adminRole.getRoleKey() : "GUEST_ADMIN";
            result.put("adminInfo", buildAdminInfo(createdAdmin, adminRoleKey));
            result.put("hasAdminAccess", true);
        }

        log.info("统一注册成功: email={}, username={}", vo.getEmail(), username);
        return result;
    }

    private List<String> getRolePermissions(Long roleId) {
        LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
        rpWrapper.eq(RolePermission::getRoleId, roleId)
                 .eq(RolePermission::getDeleted, 0);
        List<RolePermission> rpList = rolePermissionMapper.selectList(rpWrapper);
        List<String> permissions = new ArrayList<>();
        for (RolePermission rp : rpList) {
            permissions.add(rp.getPermissionIdentifier());
        }
        return permissions;
    }

    private List<Map<String, String>> buildMenus(List<String> permissions) {
        java.util.Set<String> modules = new java.util.LinkedHashSet<>();
        for (String perm : permissions) {
            String module = perm.split(":")[0];
            modules.add(module);
        }

        List<Map<String, String>> menus = new ArrayList<>();
        for (Map.Entry<String, String> entry : MODULE_MENU_MAP.entrySet()) {
            if (modules.contains(entry.getKey())) {
                Map<String, String> menu = new HashMap<>();
                menu.put("module", entry.getKey());
                menu.put("name", entry.getValue());
                menus.add(menu);
            }
        }
        return menus;
    }

    private Map<String, Object> buildAdminInfo(Admin admin, String roleKey) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", admin.getId());
        info.put("username", admin.getUsername());
        info.put("nickname", admin.getNickname());
        info.put("avatar", admin.getAvatar());
        info.put("email", admin.getEmail());
        info.put("phone", admin.getPhone());
        info.put("role", roleKey);
        return info;
    }

    private Map<String, Object> buildUserInfo(User user) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("nickname", user.getNickname());
        info.put("avatar", user.getAvatar());
        info.put("email", user.getEmail());
        info.put("phone", user.getPhone());
        info.put("role", "USER");
        return info;
    }

    @Override
    public List<RoleVO> getRoleList() {
        LambdaQueryWrapper<Role> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Role::getDeleted, 0)
                   .eq(Role::getStatus, 1)
                   .orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(queryWrapper);
        List<RoleVO> voList = new ArrayList<>();
        for (Role role : roles) {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleName(role.getRoleName());
            vo.setRoleKey(role.getRoleKey());
            vo.setDescription(role.getDescription());
            vo.setStatus(role.getStatus());
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public Admin getById(Long id) {
        return adminMapper.selectById(id);
    }

    @Override
    public void updateById(Admin admin) {
        adminMapper.updateById(admin);
    }
}
