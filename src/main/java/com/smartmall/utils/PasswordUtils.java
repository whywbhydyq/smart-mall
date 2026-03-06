package com.smartmall.utils;

import cn.hutool.crypto.digest.BCrypt;

/**
 * 密码加密工具类
 *
 * 为什么不能明文存密码？
 * 如果数据库被黑客入侵，明文密码直接泄露。
 * BCrypt 是一种单向加密算法：只能加密不能解密。
 * 验证时把用户输入的密码也加密一次，然后和数据库里的密文比较。
 *
 * 同一个密码每次加密的结果都不一样（加了随机盐），但都能验证通过。
 */
public class PasswordUtils {

    /**
     * 加密密码
     * 例如："123456" → "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
     */
    public static String encode(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt());
    }

    /**
     * 验证密码是否匹配
     *
     * @param rawPassword     用户输入的明文密码
     * @param encodedPassword 数据库中存储的加密密码
     * @return true=匹配 false=不匹配
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        return BCrypt.checkpw(rawPassword, encodedPassword);
    }
}