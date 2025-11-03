package com.minx.skipclean.service.impl;

import com.minx.skipclean.entity.User;
import com.minx.skipclean.mapper.UserMapper;
import com.minx.skipclean.service.UserService;
import com.minx.skipclean.util.JwtUtil;
import com.minx.skipclean.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;  // 注入用户Mapper

    /**
     * 注册逻辑：校验用户名/邮箱是否存在 → 加密密码 → 保存用户
     */
    @Override
    @Transactional  // 事务控制（确保数据一致性）
    public Long register(String username, String password, String email, String phone) throws Exception {
        // 1. 校验用户名是否已存在
        User existUser = userMapper.selectByUsername(username);
        if (existUser != null) {
            throw new Exception("用户名已被注册");
        }

        // 2. 校验邮箱是否已存在
        if (userMapper.selectByEmail(email) != null) {
            throw new Exception("邮箱已被注册");
        }

        // 3. 加密密码
        String encryptedPassword = PasswordUtil.encrypt(password);

        // 4. 保存用户信息
        User user = new User();
        user.setUsername(username);
        user.setPassword(encryptedPassword);
        user.setEmail(email);
        user.setPhone(phone);
        user.setStatus(1);  // 默认为正常状态

        int rows = userMapper.insert(user);
        if (rows != 1) {
            throw new Exception("注册失败，请重试");
        }

        return user.getId();  // 返回自增的用户ID
    }

    /**
     * 登录逻辑：查询用户 → 校验密码 → 生成Token → 更新登录时间
     */
    @Override
    public String login(String username, String password) throws Exception {
        // 1. 查询用户
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new Exception("用户名或密码错误");
        }

        // 2. 校验密码
        if (!PasswordUtil.matches(password, user.getPassword())) {
            throw new Exception("用户名或密码错误");
        }

        // 3. 生成JWT Token
        String token = JwtUtil.generateToken(user.getId());

        // 4. 更新最后登录时间
        userMapper.updateLastLoginTime(user.getId());

        return token;
    }

    /**
     * 从Token中解析用户ID（用于接口身份验证）
     */
    @Override
    public Long getUserIdByToken(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        return JwtUtil.getUserIdFromToken(token);
    }
}