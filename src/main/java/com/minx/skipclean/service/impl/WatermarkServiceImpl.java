package com.minx.skipclean.service.impl;

import com.minx.skipclean.entity.WatermarkRecord;
import com.minx.skipclean.mapper.WatermarkRecordMapper;
import com.minx.skipclean.service.WatermarkService;
import com.minx.skipclean.util.FileUtil;
import com.minx.skipclean.util.FastApiClient;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class WatermarkServiceImpl implements WatermarkService {

    @Autowired
    private WatermarkRecordMapper recordMapper;

    @Value("${file.upload.temp-path}")
    private String tempPath;
    @Value("${file.upload.result-path}")
    private String resultPath;

    /**
     * 上传带水印图和掩码图（无修改）
     */
    @Override
    @Transactional
    public Long uploadImages(Long userId, MultipartFile originalFile, MultipartFile maskFile) throws Exception {
        // 1. 校验文件类型
        String[] allowedTypes = {"image/jpeg", "image/png", "image/jpg"};
        if (!isFileTypeAllowed(originalFile.getContentType(), allowedTypes)) {
            throw new Exception("带水印图仅支持 JPG/PNG 格式");
        }
        if (!isFileTypeAllowed(maskFile.getContentType(), allowedTypes)) {
            throw new Exception("掩码图仅支持 JPG/PNG 格式");
        }

        // 2. 保存文件到临时目录
        String originalFilename = FileUtil.uploadFile(originalFile, tempPath);
        String maskFilename = FileUtil.uploadFile(maskFile, tempPath);

        // 3. 获取图片宽高和大小
        String originalFilePath = tempPath + originalFilename;
        int[] imageSize = FileUtil.getImageSize(originalFilePath);
        int fileSize = (int) (originalFile.getSize() / 1024);  // KB

        // 4. 创建数据库记录
        WatermarkRecord record = new WatermarkRecord();
        record.setUserId(userId);
        record.setOriginalFilename(originalFilename);
        record.setMaskFilename(maskFilename);
        record.setFileSize(fileSize);
        record.setImageWidth(imageSize[0]);
        record.setImageHeight(imageSize[1]);
        record.setProcessStatus(0);  // 0-待处理

        // 5. 保存记录
        int rows = recordMapper.insert(record);
        if (rows != 1) {
            throw new Exception("上传失败，请重试");
        }

        return record.getId();
    }

    /**
     * 处理图片（核心修改：自动创建结果目录 + 精准计时）
     */
    @Override
    @Transactional
    public void processImage(Long recordId) throws Exception {
        // 1. 查询记录
        WatermarkRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new Exception("记录不存在，ID：" + recordId);
        }

        // 2. 拼接临时文件路径
        String originalTempName = record.getOriginalFilename();
        String maskTempName = record.getMaskFilename();
        File originalTempFile = new File(tempPath + originalTempName);
        File maskTempFile = new File(tempPath + maskTempName);

        // 3. 校验文件存在性
        if (!originalTempFile.exists()) {
            throw new Exception("带水印文件不存在：" + originalTempFile.getPath());
        }
        if (!maskTempFile.exists()) {
            throw new Exception("掩码文件不存在：" + maskTempFile.getPath());
        }

        // 4. 更新状态为处理中
        record.setProcessStatus(1);
        recordMapper.updateStatusById(record);

        // 新增：记录处理开始时间（用于计算实际耗时）
        long startTime = System.currentTimeMillis();

        try {
            // 5. 调用FastAPI去水印（已正常返回结果）
            byte[] resultBytes = FastApiClient.callWatermarkRemoval(
                    originalTempFile,
                    maskTempFile,
                    512,  // 匹配FastAPI优化配置
                    1000   // 匹配FastAPI优化配置
            );

            // 6. 保存结果文件（核心修改：自动创建目录）
            String suffix = originalTempName.substring(originalTempName.lastIndexOf("."));
            String resultFileName = FileUtil.generateResultFileName(suffix);
            File resultFile = new File(resultPath + resultFileName);

            // 关键：递归创建父目录（如果不存在）
            File parentDir = resultFile.getParentFile();
            if (!parentDir.exists()) {
                boolean created = parentDir.mkdirs();  // 自动创建多级目录
                if (!created) {
                    throw new Exception("无法创建结果目录：" + parentDir.getAbsolutePath());
                }
                System.out.println("✅ 成功创建结果目录：" + parentDir.getAbsolutePath());
            }

            // 写入文件（确保字节流完整保存）
            try (FileOutputStream fos = new FileOutputStream(resultFile)) {
                fos.write(resultBytes);
                System.out.println("✅ 结果文件保存成功：" + resultFile.getAbsolutePath());
            }

            // 7. 更新状态为成功（记录实际耗时）
            record.setProcessStatus(2);
            record.setResultFilename(resultFileName);
            int actualProcessTime = (int) (System.currentTimeMillis() - startTime) / 1000;  // 秒
            record.setProcessTime(actualProcessTime);
            record.setErrorMsg(null);  // 清空错误信息
            recordMapper.updateStatusById(record);

        } catch (Exception e) {
            // 8. 更新状态为失败
            record.setProcessStatus(3);
            record.setErrorMsg("处理失败：" + e.getMessage());
            record.setResultFilename(null);
            record.setProcessTime(null);
            recordMapper.updateStatusById(record);
            throw new Exception("处理失败：" + e.getMessage());
        }
    }

    /**
     * 下载结果图（确保GET请求支持）
     */
    @Override
    public ResponseEntity<byte[]> downloadResult(Long recordId) throws IOException {
        // 1. 查询记录
        WatermarkRecord record = recordMapper.selectById(recordId);
        if (record == null || record.getResultFilename() == null) {
            return ResponseEntity.status(404).body("结果不存在".getBytes());
        }

        // 2. 拼接结果文件路径
        File resultFile = new File(resultPath + record.getResultFilename());
        if (!resultFile.exists()) {
            return ResponseEntity.status(404).body("文件已删除".getBytes());
        }

        // 3. 读取文件（使用commons-io，稳定可靠）
        byte[] imageBytes = FileUtils.readFileToByteArray(resultFile);

        // 4. 构建响应（指定正确的媒体类型）
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        // 根据文件后缀设置媒体类型
        if (record.getResultFilename().toLowerCase().endsWith(".png")) {
            headers.setContentType(MediaType.IMAGE_PNG);
        } else {
            headers.setContentType(MediaType.IMAGE_JPEG);
        }
        headers.setContentDispositionFormData("attachment", record.getResultFilename());
        headers.setContentLength(imageBytes.length);

        return new ResponseEntity<>(imageBytes, headers, org.springframework.http.HttpStatus.OK);
    }

    /**
     * 校验文件类型（无修改）
     */
    private boolean isFileTypeAllowed(String contentType, String[] allowedTypes) {
        if (contentType == null) {
            return false;
        }
        for (String type : allowedTypes) {
            if (type.equalsIgnoreCase(contentType)) {
                return true;
            }
        }
        return false;
    }
}