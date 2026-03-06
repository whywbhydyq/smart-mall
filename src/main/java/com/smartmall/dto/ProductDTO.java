package com.smartmall.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理员添加/修改商品时，前端发来的数据格式
 */
@Data
public class ProductDTO {

    /** 修改时传ID，新增时不传 */
    private Long id;

    private String name;

    private Long categoryId;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private Integer stock;

    private String mainImage;

    private String images;

    private String description;

    /** 状态: 0-下架 1-上架 */
    private Integer status;
}