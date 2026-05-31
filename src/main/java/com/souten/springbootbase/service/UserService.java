package com.souten.springbootbase.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.vo.request.UserEditVO;
import com.souten.springbootbase.vo.request.UserLoginVO;
import com.souten.springbootbase.vo.request.UserRegisterVO;
import com.souten.springbootbase.vo.response.UserStatsVO;

public interface UserService {

    Page<User> getUserList(Integer pageNum, Integer pageSize, String nickname, String phone, String memberLevel, Integer status);

    User getUserById(Long id);

    UserStatsVO getUserStats();

    void editUser(UserEditVO vo);

    void editUser(User user);

    void updateUserStatus(Long id, Integer status);

    User login(UserLoginVO vo);

    void register(UserRegisterVO vo);

    void addUser(User user);

    void recharge(Long userId, java.math.BigDecimal amount);

    boolean resetPassword(String email, String emailCode, String newPassword);
}
