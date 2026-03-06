package com.smartmall.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartmall.common.Result;
import com.smartmall.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录拦截器
 *
 * 工作流程：
 * 1. 前端每次请求都在 HTTP 头里带上 Token：
 *    Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.xxxxx
 *
 * 2. 拦截器拿到这个 Token，解析出用户信息
 *
 * 3. 解析成功 → 把用户ID存到请求属性中，放行
 *    解析失败 → 返回 401 未登录错误，拦截请求
 *
 * 类比你学过的知识：
 * 这就像操作系统中的"访问控制"，
 * Token 就是进程的"令牌"，没有令牌就不能访问受保护的资源。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtils jwtUtils;

    // 用于把 Result 对象转换成 JSON 字符串
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 请求到达 Controller 之前执行
     *
     * @return true=放行  false=拦截
     */
    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        // OPTIONS 预检请求直接放行（浏览器跨域机制会先发一个OPTIONS请求探路）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从请求头中获取 Token
        String authHeader = request.getHeader("Authorization");

        // 检查 Token 是否存在且格式正确（以 "Bearer " 开头）
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendError(response, 401, "未登录，请先登录");
            return false;   // 拦截
        }

        // 去掉 "Bearer " 前缀，拿到纯 Token 字符串
        String token = authHeader.substring(7);

        try {
            // 解析 Token
            Claims claims = jwtUtils.parseToken(token);

            // 解析成功，把用户信息存到请求属性中
            // 后续 Controller 可以通过 request.getAttribute("userId") 获取
            request.setAttribute("userId", claims.get("userId", Long.class));
            request.setAttribute("username", claims.get("username", String.class));
            request.setAttribute("role", claims.get("role", String.class));

            return true;    // 放行

        } catch (Exception e) {
            sendError(response, 401, "登录已过期，请重新登录");
            return false;   // 拦截
        }
    }

    /**
     * 向前端发送错误响应
     */
    private void sendError(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        Result<?> result = Result.error(code, message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}