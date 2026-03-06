package com.smartmall.controller;

import com.smartmall.common.Result;
import com.smartmall.service.CartService;
import com.smartmall.service.UserLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 购物车控制器
 *
 * 所有接口都需要登录（不在白名单中）
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private UserLogService userLogService;

    /**
     * 添加商品到购物车
     *
     * POST http://localhost:8080/api/cart/add
     * Body: {"productId": 1, "quantity": 1}
     * Header: Authorization: Bearer xxx
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody Map<String, Object> params,
                            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Long productId = Long.valueOf(params.get("productId").toString());
        Integer quantity = params.get("quantity") != null
                ? Integer.valueOf(params.get("quantity").toString()) : 1;

        try {
            cartService.addToCart(userId, productId, quantity);
            // ★ 记录加购行为日志
            userLogService.recordAddCart(userId, productId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取购物车列表
     *
     * GET http://localhost:8080/api/cart/list
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<Map<String, Object>> cartList = cartService.getCartList(userId);
        return Result.success(cartList);
    }

    /**
     * 修改数量
     *
     * PUT http://localhost:8080/api/cart/update
     * Body: {"cartId": 1, "quantity": 3}
     */
    @PutMapping("/update")
    public Result<Void> update(@RequestBody Map<String, Object> params,
                               HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Long cartId = Long.valueOf(params.get("cartId").toString());
        Integer quantity = Integer.valueOf(params.get("quantity").toString());

        try {
            cartService.updateQuantity(userId, cartId, quantity);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除购物车记录
     *
     * DELETE http://localhost:8080/api/cart/delete/1
     */
    @DeleteMapping("/delete/{cartId}")
    public Result<Void> delete(@PathVariable Long cartId,
                               HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            cartService.deleteCartItem(userId, cartId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 清空购物车
     *
     * DELETE http://localhost:8080/api/cart/clear
     */
    @DeleteMapping("/clear")
    public Result<Void> clear(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        cartService.clearCart(userId);
        return Result.success();
    }

    /**
     * 获取购物车商品总数量（用于显示角标）
     *
     * GET http://localhost:8080/api/cart/count
     */
    @GetMapping("/count")
    public Result<Integer> count(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(cartService.getCartCount(userId));
    }
}