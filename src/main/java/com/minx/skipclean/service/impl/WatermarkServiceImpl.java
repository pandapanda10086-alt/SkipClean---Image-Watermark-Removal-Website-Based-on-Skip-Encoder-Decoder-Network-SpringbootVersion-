package com.minx.skipclean.service.impl;

import com.minx.skipclean.entity.WatermarkRecord;
import com.minx.skipclean.mapper.WatermarkRecordMapper;
import com.minx.skipclean.service.WatermarkService;
import com.minx.skipclean.util.FileUtil;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * 图片去水印服务实现类（无Servlet API依赖）
 */
@Service
public class WatermarkServiceImpl implements WatermarkService {

    @Autowired
    private WatermarkRecordMapper recordMapper;  // 注入处理记录Mapper

    // 从配置文件读取路径和Python接口地址
    @Value("${file.upload.temp-path}")
    private String tempPath;  // 临时文件路径（原图/掩码图）
    @Value("${file.upload.result-path}")
    private String resultPath;  // 结果图保存路径
    @Value("${python.service.url}")
    private String pythonServiceUrl;  // Python去水印接口地址

    // OkHttp客户端（调用Python接口）
    private static final OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)  // 连接超时
            .readTimeout(60, TimeUnit.SECONDS)     // 读取超时
            .build();

    /**
     * 上传图片逻辑：校验格式 → 保存临时文件 → 创建处理记录
     */
    @Override
    @Transactional
    public Long uploadImages(Long userId, MultipartFile originalFile, MultipartFile maskFile) throws Exception {
        // 1. 校验文件格式（仅允许JPG/PNG）
        String[] allowedTypes = {"image/jpeg", "image/png"};
        if (!isFileTypeAllowed(originalFile.getContentType(), allowedTypes)) {
            throw new Exception("原图仅支持JPG/PNG格式");
        }
        if (!isFileTypeAllowed(maskFile.getContentType(), allowedTypes)) {
            throw new Exception("掩码图仅支持JPG/PNG格式");
        }

        // 2. 保存原图和掩码图到临时目录
        String originalFilename = FileUtil.uploadFile(originalFile, tempPath);
        String maskFilename = FileUtil.uploadFile(maskFile, tempPath);

        // 3. 获取原图宽高和大小
        String originalFilePath = tempPath + originalFilename;
        int[] imageSize = FileUtil.getImageSize(originalFilePath);
        int fileSize = (int) (originalFile.getSize() / 1024);  // 转换为KB

        // 4. 创建处理记录（状态：待处理）
        WatermarkRecord record = new WatermarkRecord();
        record.setUserId(userId);
        record.setOriginalFilename(originalFilename);
        record.setMaskFilename(maskFilename);
        record.setFileSize(fileSize);
        record.setImageWidth(imageSize[0]);
        record.setImageHeight(imageSize[1]);
        record.setProcessStatus(0);  // 0-待处理

        int rows = recordMapper.insert(record);
        if (rows != 1) {
            throw new Exception("上传失败，请重试");
        }

        return record.getId();  // 返回记录ID
    }

    /**
     * 处理图片逻辑：调用Python接口 → 保存结果图 → 更新记录状态
     */
    @Override
    @Transactional
    public void processImage(Long recordId) throws Exception {
        // 1. 查询记录
        WatermarkRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new Exception("记录不存在");
        }

        // 2. 更新状态为“处理中”
        record.setProcessStatus(1);  // 1-处理中
        recordMapper.updateStatusById(record);

        try {
            // 3. 构造请求（上传原图和掩码图到Python服务）
            File originalFile = new File(tempPath + record.getOriginalFilename());
            File maskFile = new File(tempPath + record.getMaskFilename());

// 明确使用 OkHttp 的 MediaType（避免与Spring的MediaType冲突）
            okhttp3.MediaType mediaType = okhttp3.MediaType.parse("image/*");

// 构建多部分表单请求体（兼容所有OkHttp版本的标准写法）
            RequestBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    // 原图参数：使用RequestBody.create()兼容旧版本，明确指定OkHttp的MediaType
                    .addFormDataPart(
                            "image_file",
                            originalFile.getName(),
                            RequestBody.create(mediaType, originalFile)
                    )
                    // 掩码图参数：同上
                    .addFormDataPart(
                            "mask_file",
                            maskFile.getName(),
                            RequestBody.create(mediaType, maskFile)
                    )
                    .build();

// 构建请求对象
            Request request = new Request.Builder()
                    .url(pythonServiceUrl)
                    .post(requestBody)
                    .build();

            // 4. 调用Python接口
            long startTime = System.currentTimeMillis();
            Response response = okHttpClient.newCall(request).execute();
            long endTime = System.currentTimeMillis();

            if (!response.isSuccessful()) {
                throw new Exception("Python服务返回异常：" + response.message());
            }

            // 5. 保存结果图到本地
            ResponseBody body = response.body();
            if (body == null) {
                throw new Exception("处理结果为空");
            }

            // 生成结果文件名（带时间戳）
            String originalSuffix = record.getOriginalFilename().substring(record.getOriginalFilename().lastIndexOf("."));
            String resultFilename = FileUtil.generateResultFileName(originalSuffix);
            File resultFile = new File(resultPath + resultFilename);

            // 写入文件
            try (InputStream is = body.byteStream();
                 FileOutputStream fos = new FileOutputStream(resultFile)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = is.read(buffer)) != -1) {
                    fos.write(buffer, 0, len);
                }
            }

            // 6. 更新记录状态为“成功”
            record.setProcessStatus(2);  // 2-成功
            record.setResultFilename(resultFilename);
            record.setProcessTime((int) ((endTime - startTime) / 1000));  // 耗时（秒）
            recordMapper.updateStatusById(record);

        } catch (Exception e) {
            // 7. 处理失败：更新状态为“失败”并记录错误信息
            record.setProcessStatus(3);  // 3-失败
            record.setErrorMsg(e.getMessage());
            recordMapper.updateStatusById(record);
            throw new Exception("处理失败：" + e.getMessage());
        }
    }

    /**
     * 下载结果图逻辑（基于ResponseEntity，无Servlet API依赖）
     */
    @Override
    public ResponseEntity<byte[]> downloadResult(Long recordId) throws IOException {
        // 1. 查询记录
        WatermarkRecord record = recordMapper.selectById(recordId);
        if (record == null || record.getResultFilename() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("结果图不存在".getBytes());
        }

        // 2. 读取结果图文件
        String resultFilePath = resultPath + record.getResultFilename();
        File resultFile = new File(resultFilePath);
        if (!resultFile.exists()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("结果图已删除".getBytes());
        }

        // 3. 读取文件字节数组
        byte[] imageBytes = Files.readAllBytes(Paths.get(resultFilePath));

        // 4. 设置响应头（支持浏览器下载）
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_JPEG);  // 图片类型
        headers.setContentDispositionFormData("attachment", record.getResultFilename());  // 下载文件名
        headers.setContentLength(imageBytes.length);  // 内容长度

        // 5. 返回包含图片字节的ResponseEntity
        return new ResponseEntity<>(imageBytes, headers, HttpStatus.OK);
    }

    /**
     * 辅助方法：校验文件类型是否允许
     */
    private boolean isFileTypeAllowed(String contentType, String[] allowedTypes) {
        if (contentType == null) {
            return false;  // 避免空指针异常
        }
        for (String type : allowedTypes) {
            if (type.equals(contentType)) {
                return true;
            }
        }
        return false;
    }
}