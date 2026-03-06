package com.smartmall.service;

import com.smartmall.entity.Product;

import java.util.List;

/**
 * 推荐算法业务接口
 *
 * 提供两种推荐场景：
 * 1. 基于物品的推荐：给定一个商品，推荐与它最相似的商品（商品详情页"相关推荐"）
 * 2. 基于用户的个性化推荐：根据用户历史行为，推荐可能感兴趣的商品（首页"猜你喜欢"）
 */
public interface RecommendService {

    /**
     * 计算并更新全部物品间的相似度矩阵
     * 管理员手动触发，或定时任务执行
     *
     * 这是最核心的计算过程：
     * 1. 从 user_log 表读取所有行为数据
     * 2. 构建 用户-物品 评分矩阵
     * 3. 计算所有物品对之间的余弦相似度
     * 4. 结果存入 product_similarity 表
     */
    void computeSimilarityMatrix();

    /**
     * 基于物品的相关推荐
     * "看了这个商品的人还看了..."
     *
     * @param productId 当前商品ID
     * @param topN      推荐数量
     * @return 推荐商品列表（按相似度从高到低排序）
     */
    List<Product> getRelatedProducts(Long productId, Integer topN);

    /**
     * 基于用户的个性化推荐
     * "猜你喜欢"
     *
     * @param userId 用户ID
     * @param topN   推荐数量
     * @return 推荐商品列表
     */
    List<Product> getUserRecommendations(Long userId, Integer topN);
}