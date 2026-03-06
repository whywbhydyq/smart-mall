package com.smartmall.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.common.Result;
import com.smartmall.dto.OrderCreateDTO;
import com.smartmall.entity.OrderMaster;
import com.smartmall.service.OrderService;
import com.smartmall.service.UserLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 订单控制器
 *
 * 所有接口都需要登录
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserLogService userLogService;

    /**
     * 创建订单
     *
     * POST http://localhost:8080/api/order/create
     * Body: {
     *   "address": "北京市海淀区xxx",
     *   "receiverName": "张三",
     *   "receiverPhone": "13800138000",
     *   "cartIds": [1, 2]
     * }
     */
    @PostMapping("/create")
    public Result<Map<String, Object>> create(@RequestBody OrderCreateDTO dto,
                                              HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            String orderNo = orderService.createOrder(userId, dto);
            Map<String, Object> result = new HashMap<>();
            result.put("orderNo", orderNo);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 模拟支付
     *
     * POST http://localhost:8080/api/order/pay/订单编号
     */
    @PostMapping("/pay/{orderNo}")
    public Result<Void> pay(@PathVariable String orderNo,
                            HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            orderService.payOrder(userId, orderNo);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 订单详情
     *
     * GET http://localhost:8080/api/order/detail/订单编号
     */
    @GetMapping("/detail/{orderNo}")
    public Result<Map<String, Object>> detail(@PathVariable String orderNo,
                                              HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            Map<String, Object> detail = orderService.getOrderDetail(userId, orderNo);
            return Result.success(detail);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 订单列表
     *
     * GET http://localhost:8080/api/order/list?pageNum=1&pageSize=10
     * GET http://localhost:8080/api/order/list?pageNum=1&pageSize=10&status=0  (只看待付款)
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        Page<OrderMaster> page = orderService.getOrderList(userId, pageNum, pageSize, status);

        Map<String, Object> result = new HashMap<>();
        result.put("list", page.getRecords());
        result.put("total", page.getTotal());
        result.put("pageNum", page.getCurrent());
        result.put("pageSize", page.getSize());
        result.put("pages", page.getPages());

        return Result.success(result);
    }

    /**
     * 取消订单
     *
     * PUT http://localhost:8080/api/order/cancel/订单编号
     */
    @PutMapping("/cancel/{orderNo}")
    public Result<Void> cancel(@PathVariable String orderNo,
                               HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        try {
            orderService.cancelOrder(userId, orderNo);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 记录浏览行为 ★推荐算法数据采集
     *
     * POST http://localhost:8080/api/order/log/view
     * Body: {"productId": 1, "duration": 30}
     *
     * 放在 OrderController 里只是为了减少文件数量，
     * 实际上这个接口和"行为日志"相关，不属于订单逻辑。
     */
    @PostMapping("/log/view")
    public Result<Void> recordView(@RequestBody Map<String, Object> params,
                                   HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Long productId = Long.valueOf(params.get("productId").toString());
        Integer duration = params.get("duration") != null
                ? Integer.valueOf(params.get("duration").toString()) : 0;

        userLogService.recordView(userId, productId, duration);
        return Result.success();
    }

    /**
     * 记录评分行为 ★推荐算法数据采集
     *
     * POST http://localhost:8080/api/order/log/rating
     * Body: {"productId": 1, "rating": 5}
     */
    @PostMapping("/log/rating")
    public Result<Void> recordRating(@RequestBody Map<String, Object> params,
                                     HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        Long productId = Long.valueOf(params.get("productId").toString());
        Integer rating = Integer.valueOf(params.get("rating").toString());

        try {
            userLogService.recordRating(userId, productId, rating);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}