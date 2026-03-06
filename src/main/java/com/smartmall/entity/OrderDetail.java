package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单明细实体类 —— 对应 order_detail 表
 *
 * 为什么要单独存商品名称和价格？
 * 因为商品可能改价或下架，但历史订单必须保留下单时的信息（快照）
 */
@Data
@TableName("order_detail")
public class OrderDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的订单主表ID */
    private Long orderId;

    private Long productId;

    /** 下单时的商品名称（快照） */
    private String productName;

    /** 下单时的商品图片（快照） */
    private String productImage;

    /** 下单时的单价（快照） */
    private BigDecimal unitPrice;

    /** 购买数量 */
    private Integer quantity;

    /** 小计 = 单价 × 数量 */
    private BigDecimal totalPrice;
}