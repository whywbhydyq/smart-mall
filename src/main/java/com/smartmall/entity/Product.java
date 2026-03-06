package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品实体类 —— 对应 product 表
 */
@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 所属分类ID */
    private Long categoryId;

    /** 售价 —— 用 BigDecimal 而不是 double，因为浮点数有精度问题 */
    private BigDecimal price;

    /** 原价（划线价） */
    private BigDecimal originalPrice;

    /** 库存 */
    private Integer stock;

    /** 销量 */
    private Integer sales;

    /** 主图URL */
    private String mainImage;

    /** 图片列表(JSON) */
    private String images;

    /** 商品描述 */
    private String description;

    /** 状态: 0-下架 1-上架 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}