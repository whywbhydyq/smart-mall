package com.smartmall.controller;

import com.smartmall.common.Result;
import com.smartmall.entity.Product;
import com.smartmall.service.RecommendService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 推荐接口控制器
 */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    @Autowired
    private RecommendService recommendService;

    /**
     * 触发相似度矩阵计算（管理员操作）
     *
     * POST http://localhost:8080/api/recommend/compute
     * Header: Authorization: Bearer 管理员token
     *
     * 实际项目中这个操作会用定时任务（比如每天凌晨3点自动执行），
     * 这里提供手动触发接口方便测试和演示。
     */
    @PostMapping("/compute")
    public Result<String> compute(HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "需要管理员权限");
        }

        long startTime = System.currentTimeMillis();

        try {
            recommendService.computeSimilarityMatrix();
            long costTime = System.currentTimeMillis() - startTime;
            return Result.success("相似度矩阵计算完成，耗时 " + costTime + " 毫秒");
        } catch (Exception e) {
            long costTime = System.currentTimeMillis() - startTime;
            return Result.error("计算异常（已耗时" + costTime + "ms）：" + e.getMessage());
        }
    }

    /**
     * 相关推荐（商品详情页）
     * 不需要登录，游客也能看到
     *
     * GET http://localhost:8080/api/recommend/item/1?topN=6
     */
    @GetMapping("/item/{productId}")
    public Result<List<Product>> relatedProducts(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "6") Integer topN) {

        List<Product> products = recommendService.getRelatedProducts(productId, topN);
        return Result.success(products);
    }

    /**
     * 个性化推荐（首页"猜你喜欢"）
     * 需要登录
     *
     * GET http://localhost:8080/api/recommend/user?topN=6
     * Header: Authorization: Bearer 用户token
     */
    @GetMapping("/user")
    public Result<List<Product>> userRecommendations(
            @RequestParam(defaultValue = "6") Integer topN,
            HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        List<Product> products = recommendService.getUserRecommendations(userId, topN);
        return Result.success(products);
    }
}