package com.minx.skipclean.service;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import java.io.IOException;

/**
 * 图片去水印服务接口（基于ResponseEntity处理下载，无Servlet API依赖）
 */
public interface WatermarkService {

    /**
     * 上传图片并创建处理记录
     * @param userId 用户ID（从Token解析）
     * @param originalFile 带水印的原图
     * @param maskFile 掩码图
     * @return 处理记录ID（用于查询结果）
     * @throws Exception 上传失败（格式错误/大小超限等）
     */
    Long uploadImages(Long userId, MultipartFile originalFile, MultipartFile maskFile) throws Exception;

    /**
     * 调用Python接口处理图片
     * @param recordId 处理记录ID
     * @throws Exception 处理失败（Python服务异常等）
     */
    void processImage(Long recordId) throws Exception;

    /**
     * 下载处理后的图片（返回ResponseEntity，无Servlet API依赖）
     * @param recordId 处理记录ID
     * @return 包含图片字节的ResponseEntity（支持前端下载）
     * @throws IOException 下载失败
     */
    ResponseEntity<byte[]> downloadResult(Long recordId) throws IOException;
}