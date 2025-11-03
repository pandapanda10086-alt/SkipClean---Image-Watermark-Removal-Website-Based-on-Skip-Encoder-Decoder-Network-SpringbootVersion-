package com.minx.skipclean.controller;

import com.minx.skipclean.service.UserService;
import com.minx.skipclean.service.WatermarkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 图片去水印控制器
 */
@RestController
@RequestMapping("/watermark")
public class WatermarkController {

    @Autowired
    private WatermarkService watermarkService;  // 注入图片处理服务
    @Autowired
    private UserService userService;  // 注入用户服务（用于验证Token）

    /**
     * 上传图片接口（需登录，带Token）
     * 请求示例：POST /watermark/upload
     * Header：Authorization=Bearer {token}
     * 参数：originalFile（原图）、maskFile（掩码图）
     */
    @PostMapping("/upload")
    public Map<String, Object> uploadImages(
            @RequestHeader("Authorization") String token,  // 从请求头获取Token
            @RequestParam("originalFile") MultipartFile originalFile,
            @RequestParam("maskFile") MultipartFile maskFile) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 1. 验证Token，解析用户ID
            Long userId = validateToken(token);
            if (userId == null) {
                result.put("code", 401);
                result.put("message", "Token无效或已过期");
                return result;
            }

            // 2. 调用服务层上传方法
            Long recordId = watermarkService.uploadImages(userId, originalFile, maskFile);
            result.put("code", 200);
            result.put("message", "上传成功");
            result.put("recordId", recordId);  // 返回记录ID，用于后续处理和查询
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 处理图片接口（需登录，带Token）
     * 请求示例：POST /watermark/process?recordId=1
     * Header：Authorization=Bearer {token}
     */
    @PostMapping("/process")
    public Map<String, Object> processImage(
            @RequestHeader("Authorization") String token,
            @RequestParam Long recordId) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 1. 验证Token
            Long userId = validateToken(token);
            if (userId == null) {
                result.put("code", 401);
                result.put("message", "Token无效或已过期");
                return result;
            }

            // 2. 调用服务层处理方法
            watermarkService.processImage(recordId);
            result.put("code", 200);
            result.put("message", "处理成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 下载结果图接口（需登录，带Token）
     * 请求示例：GET /watermark/download?recordId=1
     * Header：Authorization=Bearer {token}
     */
    @GetMapping("/download")
    public ResponseEntity<byte[]> downloadResult(
            @RequestHeader("Authorization") String token,
            @RequestParam Long recordId) {
        try {
            // 1. 验证Token
            Long userId = validateToken(token);
            if (userId == null) {
                return ResponseEntity.status(401).body("Token无效或已过期".getBytes());
            }

            // 2. 调用服务层下载方法
            return watermarkService.downloadResult(recordId);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(e.getMessage().getBytes());
        }
    }

    /**
     * 辅助方法：验证Token并解析用户ID（处理Bearer前缀）
     */
    private Long validateToken(String token) {
        // 移除Token中的"Bearer "前缀（如果有）
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return userService.getUserIdByToken(token);
    }
}