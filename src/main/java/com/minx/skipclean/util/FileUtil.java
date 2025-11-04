package com.minx.skipclean.util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * 文件处理工具类（上传、获取图片信息、生成文件名）
 */
public class FileUtil {

    /**
     * 上传前端文件到本地临时目录
     * @param file 前端上传的 MultipartFile
     * @param uploadDir 临时目录路径（如 ./upload/temp/）
     * @return 保存后的唯一文件名（UUID+后缀）
     * @throws IOException 保存失败时抛出
     */
    public static String uploadFile(org.springframework.web.multipart.MultipartFile file, String uploadDir) throws IOException {
        // 创建目录（不存在则创建）
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 生成唯一文件名（UUID + 原后缀）
        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = UUID.randomUUID().toString() + suffix;

        // 保存文件到本地
        File destFile = new File(uploadDir + fileName);
        file.transferTo(destFile);

        return fileName;
    }

    /**
     * 获取图片宽高
     * @param filePath 本地图片路径
     * @return int[0] 宽度，int[1] 高度
     * @throws IOException 读取失败时抛出
     */
    public static int[] getImageSize(String filePath) throws IOException {
        BufferedImage image = ImageIO.read(new File(filePath));
        int width = image.getWidth();
        int height = image.getHeight();
        image.flush();  // 释放资源
        return new int[]{width, height};
    }

    /**
     * 生成带时间戳的结果文件名
     * @param originalSuffix 原文件后缀（如 .jpg）
     * @return 结果文件名（如 watermark_removed_20241103153000.jpg）
     */
    public static String generateResultFileName(String originalSuffix) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        return "watermark_removed_" + sdf.format(new Date()) + originalSuffix;
    }
}