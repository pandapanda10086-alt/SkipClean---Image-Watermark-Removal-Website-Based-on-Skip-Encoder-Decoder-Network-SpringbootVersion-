package com.minx.skipclean.controller;

import com.minx.skipclean.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户登录注册控制器
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;  // 注入用户服务

    /**
     * 用户注册接口
     * 请求示例：POST /user/register
     * 参数：username=test&password=123456&email=test@example.com&phone=13800138000
     */
    @PostMapping("/register")
    public Map<String, Object> register(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String email,
            @RequestParam(required = false) String phone) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 调用服务层注册方法
            Long userId = userService.register(username, password, email, phone);
            result.put("code", 200);
            result.put("message", "注册成功");
            result.put("userId", userId);
        } catch (Exception e) {
            // 捕获异常并返回错误信息
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 用户登录接口
     * 请求示例：POST /user/login
     * 参数：username=test&password=123456
     */
    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestParam String username,
            @RequestParam String password) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 调用服务层登录方法，获取Token
            String token = userService.login(username, password);
            result.put("code", 200);
            result.put("message", "登录成功");
            result.put("token", token);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }
}