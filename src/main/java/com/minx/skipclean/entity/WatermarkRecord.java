package com.minx.skipclean.entity;

import lombok.Data;
import java.util.Date;

/**
 * 图片处理记录实体类（对应数据库 watermark_record 表）
 */
@Data  // Lombok 注解：自动生成 get/set 等方法
public class WatermarkRecord {
    // 记录ID（自增主键）
    private Long id;
    // 关联用户ID（外键，对应 user 表的 id）
    private Long userId;
    // 原始带水印图片文件名
    private String originalFilename;
    // 掩码图片文件名
    private String maskFilename;
    // 去水印结果图片文件名（处理成功后才不为null）
    private String resultFilename;
    // 原始图片大小（单位：KB）
    private Integer fileSize;
    // 原始图片宽度（像素）
    private Integer imageWidth;
    // 原始图片高度（像素）
    private Integer imageHeight;
    // 处理状态（0-待处理，1-处理中，2-成功，3-失败）
    private Integer processStatus = 0;
    // 处理耗时（单位：秒，成功后记录）
    private Integer processTime;
    // 错误信息（处理失败时记录）
    private String errorMsg;
    // 记录创建时间（提交处理请求时）
    private Date createTime;
    // 记录更新时间（状态变更时）
    private Date updateTime;
}