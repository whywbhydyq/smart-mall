package com.smartmall.config;

import com.smartmall.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置 —— 注册拦截器并设置哪些路径需要拦截
 *
 * 拦截规则：
 *   默认拦截所有请求 → 然后排除掉不需要登录就能访问的路径
 *
 * 类比：
 *   就像操作系统的文件权限，默认全部禁止访问，然后给特定路径开"白名单"
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")       // 拦截所有 /api/ 开头的请求
                .excludePathPatterns(             // 以下路径不拦截（白名单）
                        "/api/user/login",        // 登录接口
                        "/api/user/register",     // 注册接口
                        "/api/admin/login",       // 管理员登录
                        "/api/product/list",      // 商品列表（游客也能看）
                        "/api/product/detail/**",  // 商品详情（游客也能看）
                        "/api/product/hot",       // 热门商品
                        "/api/category/**",       // 分类列表
                        "/api/recommend/item/**"  // 相关推荐（游客也能看）
                )
                .excludePathPatterns("/hello");   // 测试接口不拦截
    }
}