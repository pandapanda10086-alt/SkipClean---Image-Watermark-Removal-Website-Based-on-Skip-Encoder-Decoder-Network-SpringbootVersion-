package com.minx.skipclean.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys; // 新版本必须导入的密钥工具类
import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类（适配 JJWT 0.11.5 版本，修复 Base64 非法字符问题）
 */
public class JwtUtil {
    // 1. 修复：密钥长度≥32字符（256位），建议从配置文件读取（这里先硬编码示例）
    private static final String SECRET_KEY = "skipclean_secret_key_1234567890_abcdefghijkl";
    // 2. Token有效期（24小时，单位：毫秒）
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000;

    /**
     * 生成签名密钥（新版本必须用 Keys.hmacShaKeyFor() 生成，确保算法兼容）
     */
    private static SecretKey getSigningKey() {
        // 将字符串密钥转为符合 HS256 算法要求的 SecretKey 对象
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes());
    }

    /**
     * 生成Token（使用新版本 API，自动生成 URL 安全 Base64 格式）
     */
    public static String generateToken(Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);

        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                // 修复：使用 getSigningKey() 生成的密钥，而非直接传字符串
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact(); // 自动生成标准 JWT 格式（含 URL 安全 Base64）
    }

    /**
     * 解析Token（使用新版本 parserBuilder()，自动兼容 '_' 字符）
     */
    public static Long getUserIdFromToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder() // 修复：用 parserBuilder() 替代旧的 parser()
                    .setSigningKey(getSigningKey()) // 用标准密钥验证
                    .build() // 构建解析器
                    .parseClaimsJws(token) // 解析 Token（自动处理 URL 安全 Base64 中的 '_'）
                    .getBody();

            // 安全提取 userId（避免类型转换异常）
            Object userIdObj = claims.get("userId");
            return userIdObj instanceof Long ? (Long) userIdObj : Long.parseLong(userIdObj.toString());
        } catch (Exception e) {
            // 捕获具体异常，便于排查（可选，建议保留日志）
            System.err.println("Token 解析失败：" + e.getMessage());
            return null;
        }
    }
}