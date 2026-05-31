package com.souten.springbootbase.service;

import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.vo.request.UnifiedLoginVO;
import com.souten.springbootbase.vo.request.UnifiedRegisterVO;
import com.souten.springbootbase.vo.response.RoleVO;

import java.util.List;
import java.util.Map;

public interface AdminService {

    /**
     * 管理员登录
     * @return Map 包含 token, permissions, menus
     */
    Map<String, Object> login(String username, String password, String roleKey, String captchaId, String captcha);

    /**
     * 统一登录（邮箱）
     */
    Map<String, Object> unifiedLogin(UnifiedLoginVO vo);

    /**
     * 统一注册
     */
    Map<String, Object> unifiedRegister(UnifiedRegisterVO vo);

    List<RoleVO> getRoleList();

    Admin getById(Long id);

    void updateById(Admin admin);
}
