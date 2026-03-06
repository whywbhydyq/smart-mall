package com.smartmall.dto;

import lombok.Data;

/**
 * 登录请求的数据格式
 *
 * 前端发来的 JSON：
 * {
 *   "username": "zhangsan",
 *   "password": "123456"
 * }
 */
@Data
public class LoginDTO {

    private String username;

    private String password;
}