package com.souten.springbootbase.service;

import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.vo.response.RoleVO;
import java.util.List;

public interface AdminService {

    Admin login(String username, String password);

    List<RoleVO> getRoleList();

    Admin getById(Integer id);
}
