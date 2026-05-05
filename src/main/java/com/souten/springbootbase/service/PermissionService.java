package com.souten.springbootbase.service;

import com.souten.springbootbase.vo.request.RoleAddVO;
import com.souten.springbootbase.vo.request.RoleEditVO;
import com.souten.springbootbase.vo.response.PermissionTreeVO;
import com.souten.springbootbase.vo.response.RoleVO;
import java.util.List;

public interface PermissionService {

    List<RoleVO> getRoleList();

    void addRole(RoleAddVO vo);

    void editRole(RoleEditVO vo);

    void deleteRole(Long id);

    PermissionTreeVO getPermissionTree();
}
