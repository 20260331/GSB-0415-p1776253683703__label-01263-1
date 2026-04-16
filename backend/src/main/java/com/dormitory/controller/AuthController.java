package com.dormitory.controller;

import com.dormitory.common.Result;
import com.dormitory.dto.LoginDTO;
import com.dormitory.entity.SysUser;
import com.dormitory.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody LoginDTO dto) {
        String token = authService.login(dto);
        return Result.success(token);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        authService.logout(username);
        return Result.success();
    }

    @GetMapping("/info")
    public Result<SysUser> info() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        SysUser user = authService.getUserInfo(username);
        return Result.success(user);
    }
}
