package com.minx.skipclean.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码加密工具（基于BCrypt，无需手动实现加密逻辑）
 */
public class PasswordUtil {
    // BCrypt加密器（单例模式，避免重复创建）
    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 加密密码（注册时使用）
     * @param rawPassword 原始明文密码
     * @return 加密后的密码（存入数据库）
     */
    public static String encrypt(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /**
     * 校验密码（登录时使用）
     * @param rawPassword 前端输入的明文密码
     * @param encodedPassword 数据库中存储的加密密码
     * @return 密码是否匹配（true-匹配，false-不匹配）
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        return encoder.matches(rawPassword, encodedPassword);
    }
}