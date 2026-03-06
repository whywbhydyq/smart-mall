package com.smartmall.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.dto.OrderCreateDTO;
import com.smartmall.entity.OrderMaster;

import java.util.Map;

/**
 * 订单业务接口
 */
public interface OrderService {

    /**
     * 创建订单
     * 流程：校验购物车 → 校验库存 → 创建订单 → 扣减库存 → 增加销量 → 删除购物车记录
     *
     * @param userId   用户ID
     * @param dto      订单创建参数
     * @return 订单编号
     */
    String createOrder(Long userId, OrderCreateDTO dto);

    /**
     * 模拟支付
     * 真实项目会对接支付宝/微信支付，这里简化为直接修改订单状态
     */
    void payOrder(Long userId, String orderNo);

    /**
     * 获取订单详情（包含订单明细中的商品信息）
     */
    Map<String, Object> getOrderDetail(Long userId, String orderNo);

    /**
     * 获取用户的订单列表（分页）
     */
    Page<OrderMaster> getOrderList(Long userId, Integer pageNum, Integer pageSize, Integer status);

    /**
     * 取消订单
     */
    void cancelOrder(Long userId, String orderNo);
}