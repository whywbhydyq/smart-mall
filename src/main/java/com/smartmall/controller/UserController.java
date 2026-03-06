package com.smartmall.controller;

import com.smartmall.common.Result;
import com.smartmall.dto.LoginDTO;
import com.smartmall.dto.RegisterDTO;
import com.smartmall.entity.User;
import com.smartmall.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户控制器 —— 处理注册、登录、获取用户信息等请求
 *
 * @RestController  = @Controller + @ResponseBody（返回 JSON 而不是网页）
 * @RequestMapping  类级别的路径前缀，所有方法的路径都以 /api/user 开头
 *
 * 本类中的三个接口：
 *   POST /api/user/register  → 注册（不需要登录）
 *   POST /api/user/login     → 登录（不需要登录）
 *   GET  /api/user/info      → 获取当前用户信息（需要登录）
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 用户注册
     *
     * @RequestBody 告诉 Spring：把前端发来的 JSON 请求体自动转换成 RegisterDTO 对象
     *
     * 请求示例：
     * POST http://localhost:8080/api/user/register
     * Content-Type: application/json
     * Body: {"username":"zhangsan","password":"123456","confirmPassword":"123456","nickname":"张三"}
     */
    @PostMapping("/register")
    public Result<User> register(@RequestBody RegisterDTO registerDTO) {
        try {
            User user = userService.register(registerDTO);
            return Result.success(user);
        } catch (RuntimeException e) {
            // Service 层抛出的异常（如"用户名已存在"），转成错误响应返回
            return Result.error(e.getMessage());
        }
    }

    /**
     * 用户登录
     *
     * 请求示例：
     * POST http://localhost:8080/api/user/login
     * Content-Type: application/json
     * Body: {"username":"zhangsan","password":"123456"}
     *
     * 成功返回：
     * {
     *   "code": 200,
     *   "message": "操作成功",
     *   "data": {
     *     "token": "eyJhbGciOiJIUzI1NiJ9.xxxxx",
     *     "user": { "id": 1, "username": "zhangsan", ... }
     *   }
     * }
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginDTO loginDTO) {
        try {
            Map<String, Object> data = userService.login(loginDTO);
            return Result.success(data);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前登录用户的信息
     *
     * 这个接口需要登录才能访问（被 JwtInterceptor 保护）
     * 拦截器解析 Token 后，会把 userId 存到 request 的属性中
     * 这里直接从 request 中取出来用
     *
     * 请求示例：
     * GET http://localhost:8080/api/user/info
     * Header: Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.xxxxx
     */
    @GetMapping("/info")
    public Result<User> getUserInfo(HttpServletRequest request) {
        // 从拦截器存的属性中获取当前用户ID
        Long userId = (Long) request.getAttribute("userId");
        User user = userService.getUserById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        return Result.success(user);
    }
}