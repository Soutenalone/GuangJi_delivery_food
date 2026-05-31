package com.souten.springbootbase.common.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Spring Security 用户详情
 * 将角色 + 权限列表转为 GrantedAuthority：
 *   - 角色 → ROLE_SUPER_ADMIN、ROLE_ADMIN 等（hasRole 自动加 ROLE_ 前缀）
 *   - 权限 → goods:view、order:add 等（用 hasAuthority 匹配）
 */
public class CustomUserDetails implements UserDetails {

    private final Long userId;
    private final String roleKey;
    private final List<String> permissions;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(Long userId, String roleKey, List<String> permissions) {
        this.userId = userId;
        this.roleKey = roleKey;
        this.permissions = permissions;
        this.authorities = buildAuthorities(roleKey, permissions);
    }

    private static Collection<? extends GrantedAuthority> buildAuthorities(String roleKey, List<String> permissions) {
        List<GrantedAuthority> list = new java.util.ArrayList<>();
        // 角色 → ROLE_xxx
        list.add(new SimpleGrantedAuthority("ROLE_" + roleKey));
        // 权限 → module:action
        if (permissions != null) {
            permissions.forEach(p -> list.add(new SimpleGrantedAuthority(p)));
        }
        return list;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRoleKey() {
        return roleKey;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return String.valueOf(userId);
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
