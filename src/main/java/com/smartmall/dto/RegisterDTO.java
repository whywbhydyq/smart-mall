package com.smartmall.dto;

import lombok.Data;

/**
 * 注册请求的数据格式
 *
 * 前端发来的 JSON：
 * {
 *   "username": "zhangsan",
 *   "password": "123456",
 *   "confirmPassword": "123456",
 *   "nickname": "张三"
 * }
 *
 * Spring Boot 会自动把 JSON 的字段映射到这个类的属性上（名字要一一对应）
 */
@Data
public class RegisterDTO {

    private String username;

    private String password;

    /** 确认密码 —— 只用于校验，不存数据库 */
    private String confirmPassword;

    /** 昵称（可选） */
    private String nickname;
}