package com.minx.skipclean.service;

import com.minx.skipclean.entity.User;

/**
 * 用户服务接口（封装登录注册业务逻辑）
 */
public interface UserService {

    /**
     * 用户注册
     * @param username 用户名
     * @param password 明文密码
     * @param email 邮箱
     * @param phone 手机号（可为null）
     * @return 注册成功的用户ID
     * @throws Exception 注册失败（用户名/邮箱已存在等）
     */
    Long register(String username, String password, String email, String phone) throws Exception;

    /**
     * 用户登录
     * @param username 用户名
     * @param password 明文密码
     * @return 生成的JWT Token
     * @throws Exception 登录失败（用户不存在/密码错误等）
     */
    String login(String username, String password) throws Exception;

    /**
     * 根据Token获取用户ID（验证身份）
     * @param token JWT Token
     * @return 用户ID（Token无效返回null）
     */
    Long getUserIdByToken(String token);
}