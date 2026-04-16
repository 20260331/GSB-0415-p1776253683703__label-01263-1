package com.dormitory.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dormitory.entity.SysUser;
import com.dormitory.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 启动时确保 admin/dormadmin 密码为 admin123，解决 data.sql 中 BCrypt 哈希可能不匹配的问题
 */
@Slf4j
@Component
public class PasswordInitRunner implements ApplicationRunner {

    private static final String DEFAULT_PASSWORD = "admin123";

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        for (String username : new String[]{"admin", "dormadmin"}) {
            SysUser user = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
            if (user != null && !passwordEncoder.matches(DEFAULT_PASSWORD, user.getPassword())) {
                String encoded = passwordEncoder.encode(DEFAULT_PASSWORD);
                sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .set(SysUser::getPassword, encoded));
                log.info("已修复用户 {} 的密码为 admin123", username);
            }
        }
    }
}
