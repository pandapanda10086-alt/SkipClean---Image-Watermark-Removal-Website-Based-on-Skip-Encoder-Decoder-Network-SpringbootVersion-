package com.minx.skipclean.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类（生成Token、解析用户ID）
 */
public class JwtUtil {
    // 密钥（实际项目建议放在配置文件中，这里简化硬编码）
    private static final String SECRET_KEY = "skipclean_secret_key_123";
    // Token有效期（24小时，单位：毫秒）
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000;

    /**
     * 生成Token（登录成功后使用）
     * @param userId 用户ID（作为Token中的唯一标识）
     * @return 生成的JWT字符串
     */
    public static String generateToken(Long userId) {
        // 设置Token的payload（自定义数据）
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);  // 存储用户ID

        // 生成Token
        return Jwts.builder()
                .setClaims(claims)  // 自定义数据
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))  // 过期时间
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)  // 签名算法+密钥
                .compact();
    }

    /**
     * 从Token中解析用户ID（接口请求时验证身份）
     * @param token JWT字符串
     * @return 用户ID（解析失败返回null）
     */
    public static Long getUserIdFromToken(String token) {
        try {
            // 解析Token
            Claims claims = Jwts.parser()
                    .setSigningKey(SECRET_KEY)
                    .parseClaimsJws(token)
                    .getBody();
            // 提取用户ID
            return Long.parseLong(claims.get("userId").toString());
        } catch (Exception e) {
            // 解析失败（Token无效/过期）
            return null;
        }
    }
}