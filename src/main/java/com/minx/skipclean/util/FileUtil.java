package com.minx.skipclean.util;

import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * 文件处理工具（上传、获取图片信息、创建目录）
 */
public class FileUtil {

    /**
     * 上传文件到指定目录（返回保存后的文件名）
     * @param file 前端上传的文件
     * @param uploadDir 保存目录（如 ./upload/temp/）
     * @return 保存后的文件名（UUID+原后缀，避免重复）
     * @throws IOException 上传失败时抛出异常
     */
    public static String uploadFile(MultipartFile file, String uploadDir) throws IOException {
        // 1. 创建目录（如果不存在）
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();  // 递归创建多级目录
        }

        // 2. 生成唯一文件名（UUID + 原文件后缀）
        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));  // 如 .jpg
        String fileName = UUID.randomUUID().toString() + suffix;  // 唯一文件名

        // 3. 保存文件到目录
        File destFile = new File(uploadDir + fileName);
        file.transferTo(destFile);

        return fileName;  // 返回保存后的文件名（用于数据库记录）
    }

    /**
     * 获取图片的宽高信息
     * @param filePath 图片文件路径
     * @return int数组 [宽度, 高度]
     * @throws IOException 读取失败时抛出异常
     */
    public static int[] getImageSize(String filePath) throws IOException {
        BufferedImage image = ImageIO.read(new File(filePath));
        int width = image.getWidth();
        int height = image.getHeight();
        image.flush();  // 释放资源
        return new int[]{width, height};
    }

    /**
     * 生成带时间戳的文件名（用于下载结果图）
     * @param originalSuffix 原文件后缀（如 .jpg）
     * @return 文件名（如 watermark_removed_20241103120000.jpg）
     */
    public static String generateResultFileName(String originalSuffix) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        return "watermark_removed_" + sdf.format(new Date()) + originalSuffix;
    }
}