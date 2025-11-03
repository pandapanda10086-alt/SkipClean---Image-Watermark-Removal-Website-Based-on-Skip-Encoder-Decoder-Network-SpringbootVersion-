package com.minx.skipclean.entity;

import lombok.Data;
import java.util.Date;

/**
 * 用户实体类（对应数据库 user 表）
 */
@Data  // Lombok 注解：自动生成 get/set/toString/equals/hashCode
public class User {
    // 用户ID（自增主键）
    private Long id;
    // 用户名（登录用，唯一）
    private String username;
    // 密码（BCrypt加密存储）
    private String password;
    // 邮箱（注册/找回密码用，唯一）
    private String email;
    // 手机号（可选，可为null）
    private String phone;
    // 状态（0-禁用，1-正常，默认1）
    private Integer status = 1;
    // 注册时间（默认当前时间）
    private Date createTime;
    // 信息更新时间（自动更新）
    private Date updateTime;
    // 最后登录时间（登录成功时更新）
    private Date lastLoginTime;
}