package com.smartmall.evaluation;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.entity.Product;
import com.smartmall.entity.ProductSimilarity;
import com.smartmall.entity.UserLog;
import com.smartmall.mapper.ProductMapper;
import com.smartmall.mapper.ProductSimilarityMapper;
import com.smartmall.mapper.UserLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 推荐算法评估实现
 *
 * 实验方法：留出法（Hold-out）
 * 将每个用户的行为数据按 8:2 分为训练集和测试集
 * 用训练集生成推荐，用测试集验证推荐效果
 *
 * 对应论文第 6.3 节
 */
@Service
public class EvaluationServiceImpl implements EvaluationService {

    @Autowired
    private UserLogMapper userLogMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private ProductSimilarityMapper productSimilarityMapper;

    /** 隐式反馈权重 */
    private static final Map<Integer, Double> ACTION_WEIGHT = Map.of(
            1, 1.0, 2, 2.0, 3, 3.0, 4, 4.0
    );

    /** 认为用户"喜欢"的最低评分阈值 */
    private static final double LIKE_THRESHOLD = 3.0;

    @Override
    public Map<String, Object> runEvaluation(int topN) {
        System.out.println("========================================");
        System.out.println("  开始算法评估实验  TopN=" + topN);
        System.out.println("========================================");

        // 1. 获取所有行为日志
        List<UserLog> allLogs = userLogMapper.selectList(null);

        // 2. 构建每个用户的评分数据
        Map<Long, Map<Long, Double>> userRatings = new HashMap<>();
        for (UserLog log : allLogs) {
            double score;
            if (log.getActionType() == 5 && log.getRating() != null) {
                score = log.getRating().doubleValue();
            } else {
                score = ACTION_WEIGHT.getOrDefault(log.getActionType(), 1.0);
            }
            userRatings.computeIfAbsent(log.getUserId(), k -> new HashMap<>());
            userRatings.get(log.getUserId()).merge(log.getProductId(), score, Math::max);
        }

        // 3. 过滤出行为足够多的用户（至少交互过5个商品）
        List<Long> validUsers = userRatings.entrySet().stream()
                .filter(e -> e.getValue().size() >= 5)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        System.out.println("有效评估用户数：" + validUsers.size());

        // 4. 获取所有上架商品ID
        QueryWrapper<Product> pqw = new QueryWrapper<>();
        pqw.eq("status", 1).select("id");
        List<Long> allProductIds = productMapper.selectList(pqw).stream()
                .map(Product::getId).collect(Collectors.toList());

        // 5. 加载相似度矩阵
        List<ProductSimilarity> allSimilarities = productSimilarityMapper.selectList(null);
        // 构建快速查询结构：productId → [(relatedId, similarity), ...]
        Map<Long, List<Map.Entry<Long, Double>>> simMap = new HashMap<>();
        for (ProductSimilarity ps : allSimilarities) {
            simMap.computeIfAbsent(ps.getProductIdA(), k -> new ArrayList<>())
                    .add(new AbstractMap.SimpleEntry<>(ps.getProductIdB(), ps.getSimilarity()));
            simMap.computeIfAbsent(ps.getProductIdB(), k -> new ArrayList<>())
                    .add(new AbstractMap.SimpleEntry<>(ps.getProductIdA(), ps.getSimilarity()));
        }

        // 6. 获取商品销量排名（热门推荐用）
        QueryWrapper<Product> salesQw = new QueryWrapper<>();
        salesQw.eq("status", 1).orderByDesc("sales");
        List<Long> popularProducts = productMapper.selectList(salesQw).stream()
                .map(Product::getId).collect(Collectors.toList());

        // 7. 对每个用户进行评估
        double[] randomP = new double[validUsers.size()];
        double[] randomR = new double[validUsers.size()];
        double[] popularP = new double[validUsers.size()];
        double[] popularR = new double[validUsers.size()];
        double[] cfP = new double[validUsers.size()];
        double[] cfR = new double[validUsers.size()];

        Random random = new Random(42);  // 固定种子保证可复现

        for (int idx = 0; idx < validUsers.size(); idx++) {
            Long userId = validUsers.get(idx);
            Map<Long, Double> ratings = userRatings.get(userId);

            // 过滤出用户"喜欢"的商品（评分 >= 阈值）
            List<Long> likedProducts = ratings.entrySet().stream()
                    .filter(e -> e.getValue() >= LIKE_THRESHOLD)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            if (likedProducts.size() < 2) continue;

            // 8:2 划分训练集和测试集
            Collections.shuffle(likedProducts, random);
            int splitPoint = (int) (likedProducts.size() * 0.8);
            Set<Long> trainSet = new HashSet<>(likedProducts.subList(0, splitPoint));
            Set<Long> testSet = new HashSet<>(likedProducts.subList(splitPoint, likedProducts.size()));

            if (testSet.isEmpty()) continue;

            // ========== 算法1：随机推荐 ==========
            List<Long> randomRec = new ArrayList<>(allProductIds);
            randomRec.removeAll(trainSet);
            Collections.shuffle(randomRec, random);
            List<Long> randomTopN = randomRec.subList(0, Math.min(topN, randomRec.size()));
            long randomHits = randomTopN.stream().filter(testSet::contains).count();
            randomP[idx] = (double) randomHits / topN;
            randomR[idx] = (double) randomHits / testSet.size();

            // ========== 算法2：热门推荐 ==========
            List<Long> popularRec = popularProducts.stream()
                    .filter(pid -> !trainSet.contains(pid))
                    .limit(topN)
                    .collect(Collectors.toList());
            long popularHits = popularRec.stream().filter(testSet::contains).count();
            popularP[idx] = (double) popularHits / topN;
            popularR[idx] = (double) popularHits / testSet.size();

            // ========== 算法3：Item-based CF ==========
            Map<Long, Double> candidateScores = new HashMap<>();
            Map<Long, Double> candidateNorms = new HashMap<>();

            for (Long trainPid : trainSet) {
                double trainScore = ratings.getOrDefault(trainPid, 3.0);
                List<Map.Entry<Long, Double>> sims = simMap.getOrDefault(trainPid, Collections.emptyList());

                for (Map.Entry<Long, Double> sim : sims) {
                    Long candidateId = sim.getKey();
                    if (trainSet.contains(candidateId)) continue;

                    double simVal = sim.getValue();
                    candidateScores.merge(candidateId, simVal * trainScore, Double::sum);
                    candidateNorms.merge(candidateId, Math.abs(simVal), Double::sum);
                }
            }

            List<Long> cfRec = candidateScores.entrySet().stream()
                    .sorted((a, b) -> {
                        double scoreA = a.getValue() / candidateNorms.getOrDefault(a.getKey(), 1.0);
                        double scoreB = b.getValue() / candidateNorms.getOrDefault(b.getKey(), 1.0);
                        return Double.compare(scoreB, scoreA);
                    })
                    .limit(topN)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            long cfHits = cfRec.stream().filter(testSet::contains).count();
            cfP[idx] = (double) cfHits / topN;
            cfR[idx] = (double) cfHits / testSet.size();
        }

        // 8. 计算平均值
        double avgRandomP = Arrays.stream(randomP).average().orElse(0);
        double avgRandomR = Arrays.stream(randomR).average().orElse(0);
        double avgPopularP = Arrays.stream(popularP).average().orElse(0);
        double avgPopularR = Arrays.stream(popularR).average().orElse(0);
        double avgCfP = Arrays.stream(cfP).average().orElse(0);
        double avgCfR = Arrays.stream(cfR).average().orElse(0);

        double randomF1 = avgRandomP + avgRandomR > 0 ? 2 * avgRandomP * avgRandomR / (avgRandomP + avgRandomR) : 0;
        double popularF1 = avgPopularP + avgPopularR > 0 ? 2 * avgPopularP * avgPopularR / (avgPopularP + avgPopularR) : 0;
        double cfF1 = avgCfP + avgCfR > 0 ? 2 * avgCfP * avgCfR / (avgCfP + avgCfR) : 0;

        // 9. 组装结果
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("evaluationUsers", validUsers.size());
        result.put("topN", topN);

        Map<String, Object> randomResult = new LinkedHashMap<>();
        randomResult.put("precision", String.format("%.4f", avgRandomP));
        randomResult.put("recall", String.format("%.4f", avgRandomR));
        randomResult.put("f1", String.format("%.4f", randomF1));
        result.put("random", randomResult);

        Map<String, Object> popularResult = new LinkedHashMap<>();
        popularResult.put("precision", String.format("%.4f", avgPopularP));
        popularResult.put("recall", String.format("%.4f", avgPopularR));
        popularResult.put("f1", String.format("%.4f", popularF1));
        result.put("popularity", popularResult);

        Map<String, Object> cfResult = new LinkedHashMap<>();
        cfResult.put("precision", String.format("%.4f", avgCfP));
        cfResult.put("recall", String.format("%.4f", avgCfR));
        cfResult.put("f1", String.format("%.4f", cfF1));
        result.put("itemBasedCF", cfResult);

        // 打印结果
        System.out.println("========================================");
        System.out.println("  算法评估实验结果  Top-" + topN);
        System.out.println("  评估用户数：" + validUsers.size());
        System.out.println("----------------------------------------");
        System.out.printf("  %-15s  P@%d     R@%d     F1@%d%n", "算法", topN, topN, topN);
        System.out.println("----------------------------------------");
        System.out.printf("  %-15s  %.4f   %.4f   %.4f%n", "Random", avgRandomP, avgRandomR, randomF1);
        System.out.printf("  %-15s  %.4f   %.4f   %.4f%n", "Popularity", avgPopularP, avgPopularR, popularF1);
        System.out.printf("  %-15s  %.4f   %.4f   %.4f%n", "Item-based CF", avgCfP, avgCfR, cfF1);
        System.out.println("========================================");

        return result;
    }
}