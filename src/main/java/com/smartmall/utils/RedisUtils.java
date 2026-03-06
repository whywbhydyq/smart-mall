package com.smartmall.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存工具类
 *
 * 封装常用操作，让 Service 层调用更简洁。
 *
 * 缓存的核心策略（论文第4.5节的内容）：
 *
 * ┌──────────────────────────────────────────────────────────────┐
 * │  缓存Key            │  缓存内容        │  过期时间  │  原因   │
 * ├──────────────────────┼─────────────────┼──────────┼─────────┤
 * │ product:hot          │ 热门商品列表     │ 30分钟   │ 热门商品│
 * │                      │                 │          │ 变化慢  │
 * ├──────────────────────┼─────────────────┼──────────┼─────────┤
 * │ product:detail:{id}  │ 单个商品详情     │ 10分钟   │ 高频访问│
 * ├──────────────────────┼─────────────────┼──────────┼─────────┤
 * │ recommend:item:{id}  │ 相关推荐列表     │ 60分钟   │ 相似度  │
 * │                      │                 │          │ 矩阵不常│
 * │                      │                 │          │ 变化    │
 * ├──────────────────────┼─────────────────┼──────────┼─────────┤
 * │ recommend:user:{id}  │ 个性化推荐列表   │ 5分钟    │ 用户行为│
 * │                      │                 │          │ 可能随时│
 * │                      │                 │          │ 变化    │
 * └──────────────────────┴─────────────────┴──────────┴─────────┘
 *
 * 为什么不同数据设不同的过期时间？
 *   - 变化慢的数据（热门商品、相似度）→ 缓存时间长 → 减少数据库压力
 *   - 变化快的数据（个性化推荐）→ 缓存时间短 → 保证数据新鲜度
 *   这就是操作系统中"缓存命中率"和"数据一致性"之间的权衡。
 */
@Component
public class RedisUtils {
    /**
     * 缓存总开关
     * 从 application.yml 读取 cache.enabled 的值
     * 设为 false 时，所有缓存操作直接跳过，模拟无缓存状态
     */
    @org.springframework.beans.factory.annotation.Value("${cache.enabled:true}")
    private boolean cacheEnabled;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // ==================== Key 前缀常量 ====================

    /** 热门商品列表 */
    public static final String KEY_HOT_PRODUCTS = "product:hot";

    /** 商品详情 product:detail:1 */
    public static final String KEY_PRODUCT_DETAIL = "product:detail:";

    /** 相关推荐 recommend:item:1 */
    public static final String KEY_RECOMMEND_ITEM = "recommend:item:";

    /** 个性化推荐 recommend:user:1 */
    public static final String KEY_RECOMMEND_USER = "recommend:user:";

    // ==================== 基础操作 ====================

    /**
     * 存入缓存（带过期时间）
     *
     * @param key     缓存键
     * @param value   缓存值（任意对象，会自动序列化为JSON）
     * @param timeout 过期时间
     * @param unit    时间单位
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        if (!cacheEnabled) return;    // ← 加这一行
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    public Object get(String key) {
        if (!cacheEnabled) return null;    // ← 加这一行
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 删除缓存
     */
    public boolean delete(String key) {
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    /**
     * 判断缓存是否存在
     */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 按前缀批量删除缓存
     * 例如：deleteByPrefix("recommend:item:") 会删除所有相关推荐缓存
     */
    public void deleteByPrefix(String prefix) {
        var keys = redisTemplate.keys(prefix + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}