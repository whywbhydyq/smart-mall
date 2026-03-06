package com.smartmall.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.common.Result;
import com.smartmall.entity.Product;
import com.smartmall.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品控制器（前台接口）
 *
 * 商品列表、详情、热门 —— 游客也能访问（在白名单中）
 */
@RestController
@RequestMapping("/api/product")
public class ProductController {

    @Autowired
    private ProductService productService;

    /**
     * 商品列表（分页 + 搜索 + 分类筛选）
     *
     * GET http://localhost:8080/api/product/list?pageNum=1&pageSize=10
     * GET http://localhost:8080/api/product/list?pageNum=1&pageSize=10&keyword=手机
     * GET http://localhost:8080/api/product/list?pageNum=1&pageSize=10&categoryId=4
     *
     * @RequestParam 从URL的查询参数中获取值
     *   required=false 表示这个参数是可选的
     *   defaultValue="1" 表示如果没传，默认值是1
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {

        Page<Product> page = productService.getProductList(pageNum, pageSize, keyword, categoryId);

        // 把分页结果组装成前端需要的格式
        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());      // 当前页的商品列表
        result.put("total", page.getTotal());        // 总记录数
        result.put("pageNum", page.getCurrent());    // 当前页码
        result.put("pageSize", page.getSize());      // 每页条数
        result.put("pages", page.getPages());        // 总页数

        return Result.success(result);
    }

    /**
     * 商品详情
     *
     * GET http://localhost:8080/api/product/detail/1
     *
     * @PathVariable 从URL路径中获取值
     *   /detail/1 → id=1
     *   /detail/5 → id=5
     */
    @GetMapping("/detail/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        try {
            Product product = productService.getProductDetail(id);
            return Result.success(product);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 热门商品
     *
     * GET http://localhost:8080/api/product/hot
     * GET http://localhost:8080/api/product/hot?limit=5
     */
    @GetMapping("/hot")
    public Result<List<Product>> hot(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Product> hotProducts = productService.getHotProducts(limit);
        return Result.success(hotProducts);
    }
}