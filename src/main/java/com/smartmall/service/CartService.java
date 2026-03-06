package com.smartmall.service;

import java.util.List;
import java.util.Map;

/**
 * 购物车业务接口
 *
 * 购物车返回的数据需要包含商品信息（名称、价格、图片），
 * 所以返回 Map 而不是 Cart 实体，方便携带额外字段。
 */
public interface CartService {

    /**
     * 添加商品到购物车
     * 如果购物车中已有该商品，数量+1
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @param quantity  数量
     */
    void addToCart(Long userId, Long productId, Integer quantity);

    /**
     * 获取用户的购物车列表
     * 返回的每条记录包含：购物车信息 + 商品名称、价格、图片
     */
    List<Map<String, Object>> getCartList(Long userId);

    /**
     * 修改购物车中某条记录的数量
     */
    void updateQuantity(Long userId, Long cartId, Integer quantity);

    /**
     * 删除购物车中的某条记录
     */
    void deleteCartItem(Long userId, Long cartId);

    /**
     * 清空用户的购物车
     */
    void clearCart(Long userId);

    /**
     * 获取购物车中选中商品的总数量
     */
    Integer getCartCount(Long userId);
}