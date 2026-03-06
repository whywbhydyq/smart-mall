package com.smartmall.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类 —— 负责生成和解析登录令牌
 *
 * JWT 是什么？
 * 用户登录成功后，服务器生成一个加密字符串（token）返回给前端。
 * 之后前端每次请求都带上这个 token，服务器解析 token 就知道"这是哪个用户"。
 * 好处：服务器不需要存 session，天然支持分布式部署。
 *
 * Token 长这样：eyJhbGciOiJIUzI1NiJ9.eyJ1c2VySWQiOjEsInVzZXJuYW1lIjoiemhhbmdzYW4ifQ.xxxxx
 * 由三部分组成：Header.Payload.Signature（头部.载荷.签名）
 */
@Component  // 注册到 Spring 容器，其他类可以通过 @Autowired 使用它
public class JwtUtils {

    /**
     * @Value 从 application.yml 中读取配置值
     * 对应 yml 中的：
     *   jwt:
     *     secret: SmartMall2024SecretKeyForJWTTokenGeneration0123456789
     *     expiration: 86400000
     */
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    /**
     * 根据密钥字符串生成加密用的 Key 对象
     */
    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT Token
     *
     * @param userId   用户ID
     * @param username 用户名
     * @param role     角色（"USER" 或 "ADMIN"）
     * @return token 字符串
     */
    public String generateToken(Long userId, String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);

        return Jwts.builder()
                .claims(claims)                                          // 载荷：存放用户信息
                .issuedAt(new Date())                                    // 签发时间：现在
                .expiration(new Date(System.currentTimeMillis() + expiration))  // 过期时间
                .signWith(getSecretKey())                                // 用密钥签名
                .compact();                                              // 生成最终的 token 字符串
    }

    /**
     * 解析 Token，获取其中的载荷信息
     *
     * @param token 前端传来的 token 字符串
     * @return Claims 对象（类似 Map，可以 get("userId") 等）
     * @throws Exception 如果 token 无效或过期，会抛出异常
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())    // 用相同的密钥验证签名
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 Token 中获取用户ID
     */
    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从 Token 中获取用户名
     */
    public String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims.get("username", String.class);
    }

    /**
     * 从 Token 中获取角色
     */
    public String getRole(String token) {
        Claims claims = parseToken(token);
        return claims.get("role", String.class);
    }

    /**
     * 验证 Token 是否有效
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}