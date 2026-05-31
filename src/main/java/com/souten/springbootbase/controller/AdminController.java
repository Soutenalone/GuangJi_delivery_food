package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.Role;
import com.souten.springbootbase.mapper.RoleMapper;
import com.souten.springbootbase.service.AdminService;
import com.souten.springbootbase.service.CaptchaService;
import com.souten.springbootbase.service.ImageUploadService;
import com.souten.springbootbase.utils.FileUploadValidator;
import com.souten.springbootbase.vo.request.AdminLoginVO;
import com.souten.springbootbase.vo.response.RoleVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Resource
    private AdminService adminService;

    @Resource
    private CaptchaService captchaService;

    @Resource
    private ImageUploadService imageUploadService;

    @Resource
    private RoleMapper roleMapper;

    /**
     * 管理员登录（无需鉴权）
     * 返回：token + permissions + menus + adminInfo
     */
    @PostMapping("/login")
    public Result login(@Valid @RequestBody AdminLoginVO vo) {
        Map<String, Object> data = adminService.login(vo.getUsername(), vo.getPassword(), vo.getRole(), vo.getCaptchaId(), vo.getCaptcha());
        return Result.success(data);
    }

    /**
     * 获取验证码（无需鉴权）
     */
    @GetMapping("/captcha")
    public Result captcha() {
        return Result.success(captchaService.generateCaptcha());
    }

    /**
     * 获取角色列表（需登录）
     */
    @GetMapping("/roles")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORDER_ADMIN', 'GOODS_ADMIN')")
    public Result roles() {
        return Result.success(adminService.getRoleList());
    }

    /**
     * 获取角色列表（公开，供登录页使用） - 只返回访客角色
     */
    @GetMapping("/roles/public")
    public Result publicRoles() {
        List<RoleVO> allRoles = adminService.getRoleList();
        // 过滤只返回访客角色
        List<RoleVO> guestRoles = allRoles.stream()
                .filter(role -> "GUEST_ADMIN".equals(role.getRoleKey()))
                .collect(java.util.stream.Collectors.toList());
        return Result.success(guestRoles);
    }

    /**
     * 获取当前登录管理员信息
     */
    @GetMapping("/info")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORDER_ADMIN', 'GOODS_ADMIN')")
    public Result getAdminInfo(@RequestAttribute("userId") Long adminId) {
        Admin admin = adminService.getById(adminId);
        if (admin == null) {
            return Result.error(500, "管理员不存在");
        }
        Role role = roleMapper.selectById(admin.getRoleId());
        String roleKey = role != null ? role.getRoleKey() : "ADMIN";
        Map<String, Object> info = new java.util.HashMap<>();
        info.put("id", admin.getId());
        info.put("username", admin.getUsername());
        info.put("nickname", admin.getNickname());
        info.put("avatar", admin.getAvatar());
        info.put("phone", admin.getPhone());
        info.put("email", admin.getEmail());
        info.put("roleId", admin.getRoleId());
        info.put("role", roleKey);
        info.put("status", admin.getStatus());
        info.put("createTime", admin.getCreateTime());
        return Result.success(info);
    }

    @PostMapping("/avatar/upload")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORDER_ADMIN', 'GOODS_ADMIN')")
    public Result uploadAvatar(@RequestAttribute("userId") Long adminId,
                               @RequestParam("file") MultipartFile file) throws IOException {
        FileUploadValidator.validateImage(file);
        Admin admin = adminService.getById(adminId);
        String oldAvatarUrl = admin != null ? admin.getAvatar() : null;
        String avatarUrl = imageUploadService.uploadAvatar(adminId, oldAvatarUrl, file);
        admin.setAvatar(avatarUrl);
        adminService.updateById(admin);
        Map<String, String> data = new HashMap<>();
        data.put("avatarUrl", avatarUrl);
        return Result.success(data);
    }

    @PutMapping("/avatar")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORDER_ADMIN', 'GOODS_ADMIN')")
    public Result updateAvatar(@RequestAttribute("userId") Long adminId,
                               @RequestBody Map<String, String> params) {
        String avatarUrl = params.get("avatarUrl");
        if (avatarUrl == null || avatarUrl.trim().isEmpty()) {
            return Result.error(com.souten.springbootbase.common.enums.ResultCodeEnum.PARAM_ERROR);
        }
        Admin admin = adminService.getById(adminId);
        admin.setAvatar(avatarUrl);
        adminService.updateById(admin);
        Map<String, String> data = new HashMap<>();
        data.put("avatarUrl", avatarUrl);
        return Result.success(data);
    }
}
