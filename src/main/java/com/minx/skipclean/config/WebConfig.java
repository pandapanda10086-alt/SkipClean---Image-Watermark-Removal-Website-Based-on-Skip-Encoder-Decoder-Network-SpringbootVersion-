package com.minx.skipclean.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 仅保留跨域配置和图片访问路径映射（极简版）
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * 跨域配置：允许前端调用所有接口
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")  // 允许所有前端域名
                .allowedMethods("GET", "POST")  // 只保留核心请求方法（简化）
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 图片访问路径映射：前端通过 /result/xxx.jpg 访问服务器保存的结果图
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 结果图保存路径（与application.yml中的file.upload.result-path对应）
        String resultPath = "file:" + System.getProperty("user.dir") + "/upload/result/";
        registry.addResourceHandler("/result/**").addResourceLocations(resultPath);
    }
}