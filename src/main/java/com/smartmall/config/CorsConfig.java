package com.smartmall.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域配置
 *
 * 什么是跨域？
 * 前端Vue运行在 http://localhost:5173
 * 后端SpringBoot运行在 http://localhost:8080
 * 浏览器默认禁止不同端口之间互相请求（安全策略）
 * 这个配置告诉浏览器："8080 允许 5173 来访问"
 */
@Configuration  // 标记这是一个配置类，Spring 启动时会自动加载
public class CorsConfig {

    @Bean   // 把这个方法的返回值注册到 Spring 容器中
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");   // 允许所有来源（开发阶段）
        config.addAllowedMethod("*");          // 允许所有HTTP方法（GET/POST/PUT/DELETE）
        config.addAllowedHeader("*");          // 允许所有请求头
        config.setAllowCredentials(true);      // 允许携带Cookie

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);  // 对所有路径生效
        return new CorsFilter(source);
    }
}