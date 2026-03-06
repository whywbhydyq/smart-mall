package com.smartmall.controller;

import com.smartmall.common.Result;
import com.smartmall.evaluation.EvaluationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 算法评估接口
 */
@RestController
@RequestMapping("/api/evaluation")
public class EvaluationController {

    @Autowired
    private EvaluationService evaluationService;

    /**
     * 运行算法评估实验
     *
     * GET http://localhost:8080/api/evaluation/run?topN=10
     */
    @GetMapping("/run")
    public Result<Map<String, Object>> run(
            @RequestParam(defaultValue = "10") int topN,
            HttpServletRequest request) {

        String role = (String) request.getAttribute("role");
        if (!"ADMIN".equals(role)) {
            return Result.error(403, "需要管理员权限");
        }

        // 运行多组 TopN 实验
        Map<String, Object> allResults = new LinkedHashMap<>();
        int[] topNList = {5, 10, 20};

        for (int n : topNList) {
            Map<String, Object> result = evaluationService.runEvaluation(n);
            allResults.put("top" + n, result);
        }

        return Result.success(allResults);
    }
}