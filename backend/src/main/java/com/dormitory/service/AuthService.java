package com.dormitory.service;

import com.dormitory.dto.LoginDTO;
import com.dormitory.entity.SysUser;

public interface AuthService {

    String login(LoginDTO dto);

    void logout(String username);

    SysUser getUserInfo(String username);
}
