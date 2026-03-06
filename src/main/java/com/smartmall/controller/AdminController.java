package com.smartmall.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.common.Result;
import com.smartmall.dto.LoginDTO;
import com.smartmall.dto.ProductDTO;
import com.smartmall.entity.Admin;
import com.smartmall.entity.Product;
import com.smartmall.mapper.AdminMapper;
import com.smartmall.service.ProductService;
import com.smartmall.utils.JwtUtils;
import com.smartmall.utils.PasswordUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员控制器
 *
 * 包含：管理员登录 + 商品管理（CRUD）
 *
 * 注意：管理员的接口都以 /api/admin 开头
 * 除了登录接口，其他都需要管理员 Token 才能访问
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private ProductService productService;

    @Autowired
    private JwtUtils jwtUtils;

    // ==================== 管理员登录 ====================

    /**
     * 管理员登录
     *
     * POST http://localhost:8080/api/admin/login
     * Body: {"username":"admin","password":"admin123"}
     *
     * 注意：第一次登录时密码还是明文，我们在这里做一个兼容处理
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginDTO loginDTO) {
        if (StrUtil.isBlank(loginDTO.getUsername()) || StrUtil.isBlank(loginDTO.getPassword())) {
            return Result.error("用户名和密码不能为空");
        }

        // 根据用户名查询管理员
        QueryWrapper<Admin> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", loginDTO.getUsername());
        Admin admin = adminMapper.selectOne(queryWrapper);

        if (admin == null) {
            return Result.error("用户名或密码错误");
        }

        // 密码验证（兼容明文密码和BCrypt加密密码）
        boolean passwordMatch;
        if (admin.getPassword().startsWith("$2a$") || admin.getPassword().startsWith("$2b$")) {
            // 密码已经是BCrypt加密的
            passwordMatch = PasswordUtils.matches(loginDTO.getPassword(), admin.getPassword());
        } else {
            // 密码还是明文（首次使用，数据库初始数据）
            passwordMatch = admin.getPassword().equals(loginDTO.getPassword());
            if (passwordMatch) {
                // 顺便把密码更新为加密格式
                admin.setPassword(PasswordUtils.encode(loginDTO.getPassword()));
                adminMapper.updateById(admin);
            }
        }

        if (!passwordMatch) {
            return Result.error("用户名或密码错误");
        }

        // 生成 Token（角色为 ADMIN）
        String token = jwtUtils.generateToken(admin.getId(), admin.getUsername(), "ADMIN");

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);

        Map<String, Object> adminInfo = new HashMap<>();
        adminInfo.put("id", admin.getId());
        adminInfo.put("username", admin.getUsername());
        adminInfo.put("role", admin.getRole());
        result.put("admin", adminInfo);

        return Result.success(result);
    }

    // ==================== 商品管理 ====================

    /**
     * 后台商品列表
     *
     * GET http://localhost:8080/api/admin/product/list?pageNum=1&pageSize=10
     */
    @GetMapping("/product/list")
    public Result<Map<String, Object>> productList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            HttpServletRequest request) {

        // 验证是否是管理员
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权访问，需要管理员权限");
        }

        Page<Product> page = productService.getAdminProductList(pageNum, pageSize, keyword, categoryId);

        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        result.put("pageNum", page.getCurrent());
        result.put("pageSize", page.getSize());
        result.put("pages", page.getPages());

        return Result.success(result);
    }

    /**
     * 添加商品
     *
     * POST http://localhost:8080/api/admin/product/add
     */
    @PostMapping("/product/add")
    public Result<Product> addProduct(@RequestBody ProductDTO productDTO,
                                      HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权操作");
        }

        try {
            Product product = productService.addProduct(productDTO);
            return Result.success(product);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改商品
     *
     * PUT http://localhost:8080/api/admin/product/update
     */
    @PutMapping("/product/update")
    public Result<Product> updateProduct(@RequestBody ProductDTO productDTO,
                                         HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权操作");
        }

        try {
            Product product = productService.updateProduct(productDTO);
            return Result.success(product);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除商品
     *
     * DELETE http://localhost:8080/api/admin/product/delete/1
     */
    @DeleteMapping("/product/delete/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id,
                                      HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权操作");
        }

        try {
            productService.deleteProduct(id);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 上架/下架商品
     *
     * PUT http://localhost:8080/api/admin/product/status/1?status=0   (下架商品1)
     * PUT http://localhost:8080/api/admin/product/status/1?status=1   (上架商品1)
     */
    @PutMapping("/product/status/{id}")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestParam Integer status,
                                     HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "无权操作");
        }

        try {
            productService.updateProductStatus(id, status);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}