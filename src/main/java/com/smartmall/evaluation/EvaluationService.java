package com.smartmall.evaluation;

import java.util.Map;

/**
 * 推荐算法评估服务接口
 */
public interface EvaluationService {

    /**
     * 执行完整的算法评估实验
     *
     * @param topN 推荐列表长度
     * @return 三种算法的评估结果
     */
    Map<String, Object> runEvaluation(int topN);
}