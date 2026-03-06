package com.smartmall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.entity.Cart;
import com.smartmall.entity.Product;
import com.smartmall.mapper.CartMapper;
import com.smartmall.mapper.ProductMapper;
import com.smartmall.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车业务实现类
 */
@Service
public class CartServiceImpl implements CartService {

    @Autowired
    private CartMapper cartMapper;

    @Autowired
    private ProductMapper productMapper;

    /**
     * 添加商品到购物车
     *
     * 逻辑：
     * 1. 检查商品是否存在且上架
     * 2. 检查购物车中是否已有该商品
     *    - 已有 → 数量累加
     *    - 没有 → 新增一条记录
     */
    @Override
    public void addToCart(Long userId, Long productId, Integer quantity) {
        // 校验商品
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        if (product.getStatus() == 0) {
            throw new RuntimeException("商品已下架");
        }
        if (quantity == null || quantity <= 0) {
            quantity = 1;
        }

        // 查询购物车中是否已有该商品
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("product_id", productId);
        Cart existCart = cartMapper.selectOne(queryWrapper);

        if (existCart != null) {
            // 已存在，数量累加
            existCart.setQuantity(existCart.getQuantity() + quantity);
            // 校验库存
            if (existCart.getQuantity() > product.getStock()) {
                throw new RuntimeException("库存不足，当前库存：" + product.getStock());
            }
            cartMapper.updateById(existCart);
        } else {
            // 不存在，新增
            if (quantity > product.getStock()) {
                throw new RuntimeException("库存不足，当前库存：" + product.getStock());
            }
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setProductId(productId);
            cart.setQuantity(quantity);
            cart.setChecked(1);  // 默认选中
            cartMapper.insert(cart);
        }
    }

    /**
     * 获取购物车列表
     *
     * 返回的每条记录是一个 Map，包含：
     * {
     *   "cartId": 1,
     *   "productId": 3,
     *   "quantity": 2,
     *   "checked": 1,
     *   "productName": "小米14 Ultra",
     *   "productPrice": 5999.00,
     *   "productImage": "xxx.jpg",
     *   "productStock": 120,
     *   "totalPrice": 11998.00        ← 单价 × 数量
     * }
     */
    @Override
    public List<Map<String, Object>> getCartList(Long userId) {
        // 查询该用户的所有购物车记录
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.orderByDesc("create_time");
        List<Cart> cartList = cartMapper.selectList(queryWrapper);

        // 组装返回数据（关联商品信息）
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (Cart cart : cartList) {
            Product product = productMapper.selectById(cart.getProductId());
            if (product == null) {
                continue;  // 商品被删除了，跳过
            }

            Map<String, Object> item = new HashMap<>();
            item.put("cartId", cart.getId());
            item.put("productId", cart.getProductId());
            item.put("quantity", cart.getQuantity());
            item.put("checked", cart.getChecked());
            item.put("productName", product.getName());
            item.put("productPrice", product.getPrice());
            item.put("productImage", product.getMainImage());
            item.put("productStock", product.getStock());
            item.put("productStatus", product.getStatus());
            // 小计 = 单价 × 数量
            item.put("totalPrice", product.getPrice().multiply(
                    new java.math.BigDecimal(cart.getQuantity())));

            resultList.add(item);
        }
        return resultList;
    }

    /**
     * 修改数量
     */
    @Override
    public void updateQuantity(Long userId, Long cartId, Integer quantity) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new RuntimeException("购物车记录不存在");
        }
        if (quantity <= 0) {
            // 数量为0，直接删除
            cartMapper.deleteById(cartId);
            return;
        }
        // 校验库存
        Product product = productMapper.selectById(cart.getProductId());
        if (product != null && quantity > product.getStock()) {
            throw new RuntimeException("库存不足，当前库存：" + product.getStock());
        }
        cart.setQuantity(quantity);
        cartMapper.updateById(cart);
    }

    /**
     * 删除购物车记录
     */
    @Override
    public void deleteCartItem(Long userId, Long cartId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new RuntimeException("购物车记录不存在");
        }
        cartMapper.deleteById(cartId);
    }

    /**
     * 清空购物车
     */
    @Override
    public void clearCart(Long userId) {
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        cartMapper.delete(queryWrapper);
    }

    /**
     * 获取购物车中选中商品的总数量
     */
    @Override
    public Integer getCartCount(Long userId) {
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("checked", 1);
        List<Cart> cartList = cartMapper.selectList(queryWrapper);
        int count = 0;
        for (Cart cart : cartList) {
            count += cart.getQuantity();
        }
        return count;
    }
}