package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车实体类 —— 对应 cart 表
 */
@Data
@TableName("cart")
public class Cart {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long productId;

    /** 数量 */
    private Integer quantity;

    /** 是否选中: 0-否 1-是 */
    private Integer checked;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}