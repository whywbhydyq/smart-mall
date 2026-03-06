package com.smartmall.controller;

import com.smartmall.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 测试接口 - 验证项目是否搭建成功
 *
 * @RestController = @Controller + @ResponseBody
 * 意思是：这个类处理HTTP请求，并且所有方法的返回值都直接作为HTTP响应体（JSON格式）
 */
@RestController
public class HelloController {

    /**
     * 最简单的测试接口
     *
     * @GetMapping("/hello") 表示：当浏览器访问 http://localhost:8080/hello 时，执行这个方法
     */
    @GetMapping("/hello")
    public Result<Map<String, Object>> hello() {
        Map<String, Object> info = new HashMap<>();
        info.put("project", "智能电商推荐系统 Smart Mall");
        info.put("author", "你的名字");           // ← 改成你的名字
        info.put("time", LocalDateTime.now().toString());
        info.put("status", "后端启动成功 ✅");
        return Result.success(info);
    }
}