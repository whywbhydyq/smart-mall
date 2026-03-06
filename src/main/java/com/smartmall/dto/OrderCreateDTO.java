package com.smartmall.dto;

import lombok.Data;

import java.util.List;

/**
 * 创建订单的请求格式
 *
 * 前端发来的 JSON：
 * {
 *   "address": "北京市海淀区xxx",
 *   "receiverName": "张三",
 *   "receiverPhone": "13800138000",
 *   "cartIds": [1, 2, 3]          ← 选中的购物车记录ID
 * }
 *
 * 下单流程：
 * 前端把用户在购物车中勾选的记录ID传过来，
 * 后端根据这些ID查出商品信息，计算总价，生成订单。
 */
@Data
public class OrderCreateDTO {

    /** 收货地址 */
    private String address;

    /** 收货人姓名 */
    private String receiverName;

    /** 收货人电话 */
    private String receiverPhone;

    /** 选中的购物车记录ID列表 */
    private List<Long> cartIds;
}