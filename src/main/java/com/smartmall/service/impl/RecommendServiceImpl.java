package com.smartmall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.entity.Product;
import com.smartmall.entity.ProductSimilarity;
import com.smartmall.entity.UserLog;
import com.smartmall.mapper.ProductMapper;
import com.smartmall.mapper.ProductSimilarityMapper;
import com.smartmall.mapper.UserLogMapper;
import com.smartmall.service.RecommendService;
import com.smartmall.service.UserLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.smartmall.utils.RedisUtils;
import java.util.*;

/**
 * ★★★ 推荐算法核心实现类 ★★★
 *
 * 算法：Item-based Collaborative Filtering（基于物品的协同过滤）
 *
 * 核心思想：
 *   如果很多用户同时喜欢商品A和商品B，那么A和B就是"相似"的。
 *   当一个新用户喜欢A时，我们就推荐B给他。
 *
 * 类比（帮助你理解和答辩）：
 *   这就像你去书店，店员说"买了《数据结构》的人也买了《算法导论》"。
 *   店员不需要了解你个人，只需要统计历史销售数据中的"共现"关系。
 *
 * 三个阶段：
 *   阶段1：构建评分矩阵（把行为日志转成数字矩阵）
 *   阶段2：计算相似度（用余弦相似度衡量物品间的关联程度）
 *   阶段3：生成推荐（根据相似度矩阵为用户挑选商品）
 */
@Service
public class RecommendServiceImpl implements RecommendService {

    @Autowired
    private UserLogMapper userLogMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private ProductSimilarityMapper productSimilarityMapper;

    @Autowired
    private UserLogService userLogService;

    @Autowired
    private RedisUtils redisUtils;
    /**
     * ========================================================================
     * 隐式反馈 → 评分转换权重
     *
     * 用户行为不都是"打分"，有些是浏览、加购等"隐式"行为。
     * 我们需要把这些行为转换成统一的数值评分：
     *
     *   行为类型    权重    理由
     *   1-浏览     1.0     只是看看，兴趣最弱
     *   2-收藏     2.0     有一定兴趣
     *   3-加购物车  3.0     有购买意向
     *   4-购买     4.0     真金白银，兴趣很强
     *   5-评分     实际值   用户明确表达的偏好（1-5分）
     *
     * 对应论文第4.4节"评分矩阵构建策略"
     * ========================================================================
     */
    private static final Map<Integer, Double> ACTION_WEIGHT_MAP = new HashMap<>();
    static {
        ACTION_WEIGHT_MAP.put(1, 1.0);   // 浏览
        ACTION_WEIGHT_MAP.put(2, 2.0);   // 收藏
        ACTION_WEIGHT_MAP.put(3, 3.0);   // 加购物车
        ACTION_WEIGHT_MAP.put(4, 4.0);   // 购买
    }

    /** 冷启动阈值：行为日志少于此数量的用户，使用热门推荐降级 */
    private static final int COLD_START_THRESHOLD = 3;

    // ========================================================================
    // 阶段1：构建用户-物品评分矩阵
    // ========================================================================

    /**
     * 从 user_log 表构建评分矩阵
     *
     * 返回格式：Map<userId, Map<productId, score>>
     *
     * 示例：
     *   用户2: {商品1: 5.0, 商品4: 4.0, 商品6: 5.0, ...}
     *   用户3: {商品2: 5.0, 商品5: 4.0, 商品7: 5.0, ...}
     *
     * 如果同一个用户对同一个商品有多条记录（比如先浏览再购买再评分），
     * 取所有记录中的最高分。
     *
     * 对应论文第4.4.1节"评分矩阵构建"
     */
    private Map<Long, Map<Long, Double>> buildRatingMatrix() {
        // 从数据库查出所有行为日志
        List<UserLog> allLogs = userLogMapper.selectList(null);

        // 构建矩阵：外层Key=用户ID，内层Key=商品ID，Value=评分
        Map<Long, Map<Long, Double>> matrix = new HashMap<>();

        for (UserLog log : allLogs) {
            Long userId = log.getUserId();
            Long productId = log.getProductId();

            // 计算这条日志对应的评分
            double score;
            if (log.getActionType() == 5 && log.getRating() != null) {
                // 显式评分：直接使用用户给的分数
                score = log.getRating().doubleValue();
            } else {
                // 隐式反馈：根据行为类型转换为评分
                score = ACTION_WEIGHT_MAP.getOrDefault(log.getActionType(), 1.0);
            }

            // 如果该用户的Map还不存在，先创建
            matrix.computeIfAbsent(userId, k -> new HashMap<>());

            // 取最高分（同一个用户对同一个商品可能有多条记录）
            Map<Long, Double> userRatings = matrix.get(userId);
            double existingScore = userRatings.getOrDefault(productId, 0.0);
            userRatings.put(productId, Math.max(existingScore, score));
        }

        return matrix;
    }

    // ========================================================================
    // 阶段2：计算物品间余弦相似度
    // ========================================================================

    /**
     * 计算并存储全部物品间的相似度矩阵
     *
     * 余弦相似度公式：
     *
     *                     Σ_u (R_ui × R_uj)
     *   sim(i, j) = ─────────────────────────────────
     *                √(Σ_u R_ui²) × √(Σ_u R_uj²)
     *
     * 其中：
     *   R_ui = 用户u对物品i的评分
     *   Σ_u  = 对所有【同时评价过物品i和物品j】的用户求和
     *
     * 直观理解：
     *   把每个物品看成一个向量，向量的每个维度是一个用户的评分。
     *   余弦相似度就是两个向量夹角的余弦值。
     *   夹角越小 → 余弦值越接近1 → 两个物品越相似。
     *
     * 你在数据结构/线性代数中学过向量的点积和模长，这里直接应用。
     *
     * 对应论文第4.4.2节"余弦相似度计算"
     * 优化点：
     * 1. 批量插入代替逐条插入（减少数据库IO次数）
     * 2. 只对有共同用户的物品对计算相似度（跳过无关商品对）
     * 3. 设置最低相似度阈值，过滤掉弱关联
     */
    @Override
    public void computeSimilarityMatrix() {
        long startTime = System.currentTimeMillis();

        // ========== 第一步：构建评分矩阵 ==========
        Map<Long, Map<Long, Double>> ratingMatrix = buildRatingMatrix();
        System.out.println("[推荐算法] 评分矩阵构建完成，用户数：" + ratingMatrix.size());

        // ========== 第二步：构建"物品-用户"倒排索引 ==========
        Map<Long, Map<Long, Double>> itemUserMatrix = new HashMap<>();

        for (Map.Entry<Long, Map<Long, Double>> userEntry : ratingMatrix.entrySet()) {
            Long userId = userEntry.getKey();
            for (Map.Entry<Long, Double> itemEntry : userEntry.getValue().entrySet()) {
                Long productId = itemEntry.getKey();
                double score = itemEntry.getValue();
                itemUserMatrix.computeIfAbsent(productId, k -> new HashMap<>());
                itemUserMatrix.get(productId).put(userId, score);
            }
        }

        List<Long> productIds = new ArrayList<>(itemUserMatrix.keySet());
        Collections.sort(productIds);
        System.out.println("[推荐算法] 参与计算的商品数：" + productIds.size());

        // ========== 第三步：预计算每个物品的模长 ==========
        Map<Long, Double> normCache = new HashMap<>();
        for (Long pid : productIds) {
            double norm = 0.0;
            for (double score : itemUserMatrix.get(pid).values()) {
                norm += score * score;
            }
            normCache.put(pid, Math.sqrt(norm));
        }

        // ========== 第四步：清空旧数据 ==========
        productSimilarityMapper.delete(null);

        // ========== 第五步：计算相似度 + 批量插入 ==========
        List<ProductSimilarity> batch = new ArrayList<>();
        int pairCount = 0;
        double SIMILARITY_THRESHOLD = 0.01;
        int BATCH_SIZE = 500;  // 每500条执行一次批量插入

        for (int i = 0; i < productIds.size(); i++) {
            Long productA = productIds.get(i);
            Map<Long, Double> usersOfA = itemUserMatrix.get(productA);
            double normA = normCache.get(productA);

            for (int j = i + 1; j < productIds.size(); j++) {
                Long productB = productIds.get(j);
                Map<Long, Double> usersOfB = itemUserMatrix.get(productB);

                // 计算点积（只遍历较小的集合，优化性能）
                double dotProduct = 0.0;
                Map<Long, Double> smaller = usersOfA.size() <= usersOfB.size() ? usersOfA : usersOfB;
                Map<Long, Double> larger = usersOfA.size() <= usersOfB.size() ? usersOfB : usersOfA;

                for (Map.Entry<Long, Double> entry : smaller.entrySet()) {
                    Double otherScore = larger.get(entry.getKey());
                    if (otherScore != null) {
                        dotProduct += entry.getValue() * otherScore;
                    }
                }

                if (dotProduct == 0) continue;

                double normB = normCache.get(productB);
                double similarity = dotProduct / (normA * normB);

                if (similarity > SIMILARITY_THRESHOLD) {
                    ProductSimilarity ps = new ProductSimilarity();
                    ps.setProductIdA(productA);
                    ps.setProductIdB(productB);
                    ps.setSimilarity(similarity);
                    batch.add(ps);
                    pairCount++;

                    // 批量插入
                    if (batch.size() >= BATCH_SIZE) {
                        productSimilarityMapper.batchInsert(batch);
                        batch.clear();
                    }
                }
            }

            // 每100个商品输出进度
            if ((i + 1) % 100 == 0) {
                System.out.println("[推荐算法] 进度：" + (i + 1) + "/" + productIds.size()
                        + "，已生成 " + pairCount + " 条相似度记录");
            }
        }

        // 插入剩余记录
        if (!batch.isEmpty()) {
            productSimilarityMapper.batchInsert(batch);
        }

        // 清除推荐缓存
        redisUtils.deleteByPrefix(RedisUtils.KEY_RECOMMEND_ITEM);
        redisUtils.deleteByPrefix(RedisUtils.KEY_RECOMMEND_USER);

        long costTime = System.currentTimeMillis() - startTime;
        System.out.println("========================================");
        System.out.println("  相似度矩阵计算完成！");
        System.out.println("  参与计算的商品数：" + productIds.size());
        System.out.println("  生成的相似度记录数：" + pairCount);
        System.out.println("  总耗时：" + costTime + " 毫秒（" + costTime / 1000 + " 秒）");
        System.out.println("========================================");
    }
    // ========================================================================
    // 阶段3：生成推荐列表
    // ========================================================================

    /**
     * 基于物品的相关推荐（带缓存）
     *
     * 缓存策略：
     *   Key = recommend:item:{productId}
     *   过期时间 = 60分钟
     *
     * 为什么缓存60分钟？
     *   相似度矩阵只有管理员手动触发才会重新计算，
     *   所以推荐结果在两次计算之间不会变化，
     *   60分钟是一个安全的缓存窗口。
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Product> getRelatedProducts(Long productId, Integer topN) {
        if (topN == null || topN <= 0) {
            topN = 6;
        }

        // 1. 先查缓存
        String cacheKey = RedisUtils.KEY_RECOMMEND_ITEM + productId;
        Object cached = redisUtils.get(cacheKey);
        if (cached != null) {
            System.out.println("[Cache HIT] 相关推荐 productId=" + productId);
            return (List<Product>) cached;
        }

        // 2. 缓存未命中，执行推荐算法
        System.out.println("[Cache MISS] 相关推荐 productId=" + productId + "，执行算法计算");

        // ---------- 以下是原来的算法逻辑 ----------
        QueryWrapper<ProductSimilarity> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("product_id_a", productId)
                .or()
                .eq("product_id_b", productId);
        queryWrapper.orderByDesc("similarity");
        List<ProductSimilarity> similarities = productSimilarityMapper.selectList(queryWrapper);

        Map<Long, Double> similarProducts = new LinkedHashMap<>();
        for (ProductSimilarity ps : similarities) {
            Long relatedId;
            if (ps.getProductIdA().equals(productId)) {
                relatedId = ps.getProductIdB();
            } else {
                relatedId = ps.getProductIdA();
            }
            if (!similarProducts.containsKey(relatedId)) {
                similarProducts.put(relatedId, ps.getSimilarity());
            }
        }

        List<Product> result = new ArrayList<>();
        int count = 0;
        for (Map.Entry<Long, Double> entry : similarProducts.entrySet()) {
            if (count >= topN) break;
            Product product = productMapper.selectById(entry.getKey());
            if (product != null && product.getStatus() == 1) {
                result.add(product);
                count++;
            }
        }

        if (result.size() < topN) {
            fillWithHotProducts(result, topN, productId);
        }
        // ---------- 算法逻辑结束 ----------

        // 3. 存入缓存，60分钟过期
        redisUtils.set(cacheKey, result, 60, java.util.concurrent.TimeUnit.MINUTES);

        return result;
    }

    /**
     * 基于用户的个性化推荐（带缓存）
     *
     * 缓存策略：
     *   Key = recommend:user:{userId}
     *   过期时间 = 5分钟
     *
     * 为什么只缓存5分钟？
     *   用户可能随时产生新行为（浏览、购买），
     *   推荐结果需要相对及时地反映用户最新的兴趣。
     *   5分钟是"实时性"和"性能"的平衡点。
     *
     * 对应论文中的讨论：
     *   "缓存时间越短，推荐结果越新鲜，但数据库压力越大。
     *    缓存时间越长，性能越好，但推荐可能过时。
     *    本系统根据数据变化频率，为不同类型的推荐设置差异化的 TTL。"
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Product> getUserRecommendations(Long userId, Integer topN) {
        if (topN == null || topN <= 0) {
            topN = 6;
        }

        // ========== 冷启动检测（冷启动用户不缓存） ==========
        int logCount = userLogService.getUserLogCount(userId);
        if (logCount < COLD_START_THRESHOLD) {
            return getHotProductsAsFallback(topN);
        }

        // 1. 先查缓存
        String cacheKey = RedisUtils.KEY_RECOMMEND_USER + userId;
        Object cached = redisUtils.get(cacheKey);
        if (cached != null) {
            System.out.println("[Cache HIT] 个性化推荐 userId=" + userId);
            return (List<Product>) cached;
        }

        // 2. 缓存未命中，执行推荐算法
        System.out.println("[Cache MISS] 个性化推荐 userId=" + userId + "，执行算法计算");

        // ---------- 以下是原来的算法逻辑 ----------
        Map<Long, Map<Long, Double>> ratingMatrix = buildRatingMatrix();
        Map<Long, Double> userRatings = ratingMatrix.get(userId);

        if (userRatings == null || userRatings.isEmpty()) {
            return getHotProductsAsFallback(topN);
        }

        Set<Long> interactedProducts = userRatings.keySet();
        Map<Long, Double> candidateScores = new HashMap<>();
        Map<Long, Double> candidateNorms = new HashMap<>();

        for (Map.Entry<Long, Double> entry : userRatings.entrySet()) {
            Long interactedProductId = entry.getKey();
            double userScore = entry.getValue();

            QueryWrapper<ProductSimilarity> qw = new QueryWrapper<>();
            qw.eq("product_id_a", interactedProductId)
                    .or()
                    .eq("product_id_b", interactedProductId);
            List<ProductSimilarity> similarities = productSimilarityMapper.selectList(qw);

            for (ProductSimilarity ps : similarities) {
                Long candidateId;
                if (ps.getProductIdA().equals(interactedProductId)) {
                    candidateId = ps.getProductIdB();
                } else {
                    candidateId = ps.getProductIdA();
                }

                if (interactedProducts.contains(candidateId)) {
                    continue;
                }

                double weightedScore = ps.getSimilarity() * userScore;
                candidateScores.merge(candidateId, weightedScore, Double::sum);
                candidateNorms.merge(candidateId, Math.abs(ps.getSimilarity()), Double::sum);
            }
        }

        List<Map.Entry<Long, Double>> sortedCandidates = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : candidateScores.entrySet()) {
            Long candidateId = entry.getKey();
            double norm = candidateNorms.getOrDefault(candidateId, 1.0);
            double predictedScore = entry.getValue() / norm;
            sortedCandidates.add(new AbstractMap.SimpleEntry<>(candidateId, predictedScore));
        }

        sortedCandidates.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<Product> result = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : sortedCandidates) {
            if (result.size() >= topN) break;
            Product product = productMapper.selectById(entry.getKey());
            if (product != null && product.getStatus() == 1) {
                result.add(product);
            }
        }

        if (result.size() < topN) {
            fillWithHotProducts(result, topN, null);
        }
        // ---------- 算法逻辑结束 ----------

        // 3. 存入缓存，5分钟过期
        redisUtils.set(cacheKey, result, 5, java.util.concurrent.TimeUnit.MINUTES);

        return result;
    }

    // ========================================================================
    // 辅助方法
    // ========================================================================

    /**
     * 热门商品降级推荐（冷启动兜底策略）
     *
     * 当用户行为数据不足时，直接推荐全站热门商品（按销量排序）
     *
     * 对应论文第4.4.3节"场景C：冷启动策略"
     */
    private List<Product> getHotProductsAsFallback(int topN) {
        QueryWrapper<Product> qw = new QueryWrapper<>();
        qw.eq("status", 1);
        qw.orderByDesc("sales");
        qw.last("LIMIT " + topN);
        return productMapper.selectList(qw);
    }

    /**
     * 用热门商品补充推荐列表
     * 当相似度计算结果不够 topN 个时调用
     *
     * @param result          当前已有的推荐列表
     * @param topN            需要的总数
     * @param excludeProductId 需要排除的商品ID（比如当前正在看的商品）
     */
    private void fillWithHotProducts(List<Product> result, int topN, Long excludeProductId) {
        // 收集已有推荐中的商品ID，避免重复
        Set<Long> existingIds = new HashSet<>();
        for (Product p : result) {
            existingIds.add(p.getId());
        }
        if (excludeProductId != null) {
            existingIds.add(excludeProductId);
        }

        // 查询热门商品
        QueryWrapper<Product> qw = new QueryWrapper<>();
        qw.eq("status", 1);
        qw.orderByDesc("sales");
        qw.last("LIMIT " + (topN + existingIds.size()));  // 多查一些，因为要排除
        List<Product> hotProducts = productMapper.selectList(qw);

        for (Product product : hotProducts) {
            if (result.size() >= topN) break;
            if (!existingIds.contains(product.getId())) {
                result.add(product);
                existingIds.add(product.getId());
            }
        }
    }
}