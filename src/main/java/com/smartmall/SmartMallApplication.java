package com.smartmall;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 智能电商推荐系统 - 启动类
 *
 * @SpringBootApplication 这一个注解包含了三个功能：
 *   1. 标记这是一个Spring Boot应用
 *   2. 开启自动配置（根据pom.xml里的依赖，自动配置好数据库连接、Web服务器等）
 *   3. 开启组件扫描（自动找到所有带@Controller、@Service等注解的类并注册）
 *
 * @MapperScan 告诉MyBatis-Plus去哪个包下面找数据库操作接口
 */
@SpringBootApplication
@MapperScan("com.smartmall.mapper")
public class SmartMallApplication {

    public static void main(String[] args) {
        // 这一行代码就启动了整个Web服务器（内置Tomcat）
        SpringApplication.run(SmartMallApplication.class, args);
        System.out.println("==================================");
        System.out.println("  Smart Mall 启动成功！");
        System.out.println("  访问: http://localhost:8080/hello");
        System.out.println("==================================");
    }
}