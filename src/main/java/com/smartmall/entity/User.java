package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体类 —— 对应数据库的 user 表
 *
 * @Data        Lombok注解，自动生成所有字段的 getter/setter/toString
 * @TableName   告诉 MyBatis-Plus 这个类对应哪张数据库表
 * @TableId     标记主键字段，IdType.AUTO 表示数据库自增
 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String email;

    private String phone;

    private String avatar;

    /** 状态: 0-禁用 1-正常 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}