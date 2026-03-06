package com.smartmall.service;

/**
 * 用户行为日志业务接口
 *
 * ★ 这是推荐算法的数据采集层
 *
 * 每当用户发生以下行为时，调用对应方法记录日志：
 *   浏览商品详情 → recordView
 *   加入购物车   → recordAddCart
 *   购买商品     → recordPurchase
 *   评分         → recordRating
 *
 * 这些日志数据最终会被推荐算法读取，构建"用户-物品"评分矩阵。
 */
public interface UserLogService {

    /**
     * 记录浏览行为
     *
     * @param userId    用户ID
     * @param productId 商品ID
     * @param duration  浏览时长(秒)，前端通过计时器计算
     */
    void recordView(Long userId, Long productId, Integer duration);

    /**
     * 记录加购物车行为
     */
    void recordAddCart(Long userId, Long productId);

    /**
     * 记录购买行为
     */
    void recordPurchase(Long userId, Long productId);

    /**
     * 记录评分行为
     *
     * @param rating 评分(1-5)
     */
    void recordRating(Long userId, Long productId, Integer rating);

    /**
     * 获取某用户的行为日志数量（用于判断是否冷启动用户）
     */
    int getUserLogCount(Long userId);
}