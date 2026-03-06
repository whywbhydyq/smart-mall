package com.smartmall.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.dto.OrderCreateDTO;
import com.smartmall.entity.*;
import com.smartmall.mapper.*;
import com.smartmall.service.OrderService;
import com.smartmall.service.UserLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 订单业务实现类
 *
 * @Transactional 事务注解
 * 下单操作涉及多张表（订单表、订单明细表、商品表、购物车表），
 * 必须保证这些操作"要么全部成功，要么全部回滚"。
 * 这就是你数据结构课/操作系统课学过的"事务的原子性"。
 */
@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMasterMapper orderMasterMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private CartMapper cartMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private UserLogService userLogService;

    /**
     * 创建订单
     *
     * 完整流程：
     * 1. 校验参数
     * 2. 查询购物车中选中的记录
     * 3. 校验每个商品的库存
     * 4. 计算订单总价
     * 5. 创建订单主记录
     * 6. 创建订单明细记录（每个商品一条）
     * 7. 扣减库存 + 增加销量
     * 8. 删除已下单的购物车记录
     * 9. 记录用户购买行为日志（为推荐算法提供数据）
     */
    @Override
    @Transactional  // 开启事务：中间任何一步失败，之前的操作全部撤销
    public String createOrder(Long userId, OrderCreateDTO dto) {

        // ========== 1. 参数校验 ==========
        if (dto.getCartIds() == null || dto.getCartIds().isEmpty()) {
            throw new RuntimeException("请选择要结算的商品");
        }
        if (StrUtil.isBlank(dto.getAddress())) {
            throw new RuntimeException("请填写收货地址");
        }
        if (StrUtil.isBlank(dto.getReceiverName())) {
            throw new RuntimeException("请填写收货人姓名");
        }
        if (StrUtil.isBlank(dto.getReceiverPhone())) {
            throw new RuntimeException("请填写收货人电话");
        }

        // ========== 2. 查询选中的购物车记录 ==========
        List<Cart> cartList = new ArrayList<>();
        for (Long cartId : dto.getCartIds()) {
            Cart cart = cartMapper.selectById(cartId);
            if (cart == null || !cart.getUserId().equals(userId)) {
                throw new RuntimeException("购物车记录不存在，ID: " + cartId);
            }
            cartList.add(cart);
        }

        // ========== 3. 校验库存 & 准备订单明细数据 ==========
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderDetail> detailList = new ArrayList<>();
        // 记录购买了哪些商品（用于步骤9写日志）
        List<Long> purchasedProductIds = new ArrayList<>();

        for (Cart cart : cartList) {
            Product product = productMapper.selectById(cart.getProductId());
            if (product == null) {
                throw new RuntimeException("商品不存在：" + cart.getProductId());
            }
            if (product.getStatus() == 0) {
                throw new RuntimeException("商品已下架：" + product.getName());
            }
            if (product.getStock() < cart.getQuantity()) {
                throw new RuntimeException("库存不足：" + product.getName()
                        + "，库存：" + product.getStock()
                        + "，需要：" + cart.getQuantity());
            }

            // 计算小计
            BigDecimal itemTotal = product.getPrice().multiply(
                    new BigDecimal(cart.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);

            // 构建订单明细
            OrderDetail detail = new OrderDetail();
            detail.setProductId(product.getId());
            detail.setProductName(product.getName());       // 快照
            detail.setProductImage(product.getMainImage()); // 快照
            detail.setUnitPrice(product.getPrice());        // 快照
            detail.setQuantity(cart.getQuantity());
            detail.setTotalPrice(itemTotal);
            detailList.add(detail);

            purchasedProductIds.add(product.getId());
        }

        // ========== 4. 生成订单编号 ==========
        // IdUtil.getSnowflakeNextIdStr() 是 Hutool 提供的雪花算法，生成全局唯一ID
        String orderNo = IdUtil.getSnowflakeNextIdStr();

        // ========== 5. 创建订单主记录 ==========
        OrderMaster order = new OrderMaster();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);  // 简化处理：实付=总价（没有优惠券功能）
        order.setStatus(0);               // 待付款
        order.setAddress(dto.getAddress());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        orderMasterMapper.insert(order);

        // ========== 6. 创建订单明细记录 ==========
        for (OrderDetail detail : detailList) {
            detail.setOrderId(order.getId());  // 关联订单主表
            orderDetailMapper.insert(detail);
        }

        // ========== 7. 扣减库存 + 增加销量 ==========
        for (Cart cart : cartList) {
            Product product = productMapper.selectById(cart.getProductId());
            product.setStock(product.getStock() - cart.getQuantity());
            product.setSales(product.getSales() + cart.getQuantity());
            productMapper.updateById(product);
        }

        // ========== 8. 删除已下单的购物车记录 ==========
        for (Cart cart : cartList) {
            cartMapper.deleteById(cart.getId());
        }

        // ========== 9. 记录购买行为日志 ★推荐算法数据采集 ==========
        for (Long productId : purchasedProductIds) {
            userLogService.recordPurchase(userId, productId);
        }

        return orderNo;
    }

    /**
     * 模拟支付
     */
    @Override
    public void payOrder(Long userId, String orderNo) {
        OrderMaster order = getOrderByNo(userId, orderNo);

        if (order.getStatus() != 0) {
            throw new RuntimeException("订单状态不正确，无法支付");
        }

        order.setStatus(1);                    // 改为已付款
        order.setPayTime(LocalDateTime.now()); // 记录支付时间
        orderMasterMapper.updateById(order);
    }

    /**
     * 获取订单详情
     *
     * 返回格式：
     * {
     *   "order": { 订单主信息 },
     *   "details": [ 订单明细列表 ]
     * }
     */
    @Override
    public Map<String, Object> getOrderDetail(Long userId, String orderNo) {
        OrderMaster order = getOrderByNo(userId, orderNo);

        // 查询订单明细
        QueryWrapper<OrderDetail> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", order.getId());
        List<OrderDetail> details = orderDetailMapper.selectList(queryWrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("order", order);
        result.put("details", details);
        return result;
    }

    /**
     * 用户的订单列表（分页）
     *
     * @param status 订单状态筛选（可选，null表示查全部）
     */
    @Override
    public Page<OrderMaster> getOrderList(Long userId, Integer pageNum,
                                          Integer pageSize, Integer status) {
        Page<OrderMaster> page = new Page<>(pageNum, pageSize);
        QueryWrapper<OrderMaster> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        queryWrapper.orderByDesc("create_time");
        return orderMasterMapper.selectPage(page, queryWrapper);
    }

    /**
     * 取消订单
     */
    @Override
    public void cancelOrder(Long userId, String orderNo) {
        OrderMaster order = getOrderByNo(userId, orderNo);

        if (order.getStatus() != 0) {
            throw new RuntimeException("只能取消待付款的订单");
        }

        // 修改状态为已取消
        order.setStatus(4);
        orderMasterMapper.updateById(order);

        // 恢复库存
        QueryWrapper<OrderDetail> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_id", order.getId());
        List<OrderDetail> details = orderDetailMapper.selectList(queryWrapper);
        for (OrderDetail detail : details) {
            Product product = productMapper.selectById(detail.getProductId());
            if (product != null) {
                product.setStock(product.getStock() + detail.getQuantity());
                product.setSales(product.getSales() - detail.getQuantity());
                productMapper.updateById(product);
            }
        }
    }

    /**
     * 内部方法：根据订单编号查询订单，同时校验是否属于该用户
     */
    private OrderMaster getOrderByNo(Long userId, String orderNo) {
        QueryWrapper<OrderMaster> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("order_no", orderNo);
        OrderMaster order = orderMasterMapper.selectOne(queryWrapper);

        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("无权查看此订单");
        }
        return order;
    }
}