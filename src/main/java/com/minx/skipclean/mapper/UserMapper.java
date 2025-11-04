package com.minx.skipclean.mapper;

import com.minx.skipclean.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户用户表的Mapper接口
 */
@Mapper  // 标记为MyBatis映射接口
public interface UserMapper {

    /**
     * 新增用户（注册）
     * @param user 用户实体（包含username、password、email等信息）
     * @return 影响行数（1-成功，0-失败）
     */
    int insert(User user);

    /**
     * 根据用户名查询用户（登录用）
     * @param username 用户名
     * @return 用户实体
     */
    User selectByUsername(@Param("username") String username);  // 添加注解

    /**
     * 根据邮箱查询用户（注册时判断邮箱是否已存在）
     * @param email 邮箱
     * @return 用户实体（存在则返回，无则null）
     */
    User selectByEmail(String email);

    /**
     * 更新用户最后登录时间
     * @param userId 用户ID
     * @return 影响行数
     */
    int updateLastLoginTime(Long userId);
}