package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物品相似度矩阵实体类 —— 对应 product_similarity 表
 *
 * ★ 这是推荐算法的计算结果
 * 存储任意两个商品之间的余弦相似度
 */
@Data
@TableName("product_similarity")
public class ProductSimilarity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 商品A的ID */
    private Long productIdA;

    /** 商品B的ID */
    private Long productIdB;

    /** 余弦相似度，范围 0~1 */
    private Double similarity;

    private LocalDateTime updateTime;
}