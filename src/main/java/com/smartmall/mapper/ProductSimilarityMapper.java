package com.smartmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmall.entity.ProductSimilarity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductSimilarityMapper extends BaseMapper<ProductSimilarity> {

    /**
     * 批量插入相似度记录
     *
     * 一条SQL插入多条数据：
     * INSERT INTO product_similarity (product_id_a, product_id_b, similarity)
     * VALUES (1,2,0.85), (1,3,0.72), (1,4,0.91), ...
     *
     * 对比逐条插入：
     *   逐条：130,000 次网络往返 → 慢
     *   批量：130,000 ÷ 500 = 260 次网络往返 → 快500倍
     *
     * 这就是你数据结构课学的"批处理"思想。
     */
    @Insert("<script>" +
            "INSERT INTO product_similarity (product_id_a, product_id_b, similarity) VALUES " +
            "<foreach collection='list' item='item' separator=','>" +
            "(#{item.productIdA}, #{item.productIdB}, #{item.similarity})" +
            "</foreach>" +
            "</script>")
    int batchInsert(@Param("list") List<ProductSimilarity> list);
}