package com.minx.skipclean.util;

import okhttp3.*;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class FastApiClient {

    private static final String FASTAPI_URL = "http://localhost:8000/remove-watermark";
    private static OkHttpClient client;

    static {
        // 关键：设置超时为3000秒（50分钟）
        client = new OkHttpClient.Builder()
                .connectTimeout(3000, TimeUnit.SECONDS)       // 连接超时：3000秒
                .readTimeout(3000, TimeUnit.SECONDS)          // 读取响应超时：3000秒（核心）
                .writeTimeout(3000, TimeUnit.SECONDS)         // 发送数据超时：3000秒
                .callTimeout(3010, TimeUnit.SECONDS)          // 总超时：3010秒（留10秒缓冲）
                .build();

        // 打印超时配置，验证生效
        System.err.println("===== OkHttp 超时配置（秒） =====");
        System.err.println("连接超时：" + client.connectTimeoutMillis() / 1000);
        System.err.println("读取超时：" + client.readTimeoutMillis() / 1000);
        System.err.println("总超时：" + client.callTimeoutMillis() / 1000);
        System.err.println("=================================");
    }

    private FastApiClient() {}

    public static byte[] callWatermarkRemoval(
            File originalFile,
            File maskFile,
            int maxDim,
            int trainingSteps
    ) throws IOException {
        System.out.println("当前请求使用的超时（秒）：读取=" + client.readTimeoutMillis()/1000);

        MediaType originalMediaType = getFileMediaType(originalFile);
        MediaType maskMediaType = getFileMediaType(maskFile);

        MultipartBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("image_file", originalFile.getName(), RequestBody.create(originalMediaType, originalFile))
                .addFormDataPart("mask_file", maskFile.getName(), RequestBody.create(maskMediaType, maskFile))
                .addFormDataPart("max_dim", String.valueOf(maxDim))
                .addFormDataPart("training_steps", String.valueOf(trainingSteps))
                .addFormDataPart("lr", "0.01")
                .addFormDataPart("reg_noise", "0.03")
                .build();

        Request request = new Request.Builder()
                .url(FASTAPI_URL)
                .post(requestBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "无详情";
                throw new IOException("FastAPI 错误：状态码=" + response.code() + "，信息=" + errorBody);
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("FastAPI 返回空结果");
            }
            return body.bytes();
        } catch (IOException e) {
            System.err.println("请求超时详情：" + e.getMessage());
            throw new IOException("处理超时（请检查 OkHttp 超时配置）：" + e.getMessage());
        }
    }

    private static MediaType getFileMediaType(File file) {
        String fileName = file.getName().toLowerCase();
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return MediaType.parse("image/jpeg");
        } else if (fileName.endsWith(".png")) {
            return MediaType.parse("image/png");
        } else {
            throw new IllegalArgumentException("不支持的格式：" + fileName);
        }
    }
}