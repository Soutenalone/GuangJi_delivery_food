package com.souten.springbootbase.vo.request;

import lombok.Data;

@Data
public class UserInfoUpdateVO {
    private String nickname;
    private String email;
    private String avatar;
}
