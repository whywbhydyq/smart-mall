package com.smartmall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.entity.UserLog;
import com.smartmall.mapper.UserLogMapper;
import com.smartmall.service.UserLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 用户行为日志业务实现类
 *
 * ★ 推荐算法的数据源
 *
 * 行为类型编码：
 *   1 = 浏览    权重低（看一眼而已）
 *   2 = 收藏    权重中（有兴趣）
 *   3 = 加购物车 权重中高（有购买意向）
 *   4 = 购买    权重高（真金白银）
 *   5 = 评分    权重最高（明确表达了喜好程度）
 *
 * 后续推荐算法会读取这些日志，
 * 把不同行为转换成评分值，构建"用户-物品"评分矩阵。
 */
@Service
public class UserLogServiceImpl implements UserLogService {

    @Autowired
    private UserLogMapper userLogMapper;

    @Override
    public void recordView(Long userId, Long productId, Integer duration) {
        UserLog log = new UserLog();
        log.setUserId(userId);
        log.setProductId(productId);
        log.setActionType(1);   // 浏览
        log.setDuration(duration != null ? duration : 0);
        userLogMapper.insert(log);
    }

    @Override
    public void recordAddCart(Long userId, Long productId) {
        UserLog log = new UserLog();
        log.setUserId(userId);
        log.setProductId(productId);
        log.setActionType(3);   // 加购物车
        userLogMapper.insert(log);
    }

    @Override
    public void recordPurchase(Long userId, Long productId) {
        UserLog log = new UserLog();
        log.setUserId(userId);
        log.setProductId(productId);
        log.setActionType(4);   // 购买
        userLogMapper.insert(log);
    }

    @Override
    public void recordRating(Long userId, Long productId, Integer rating) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new RuntimeException("评分需在1-5之间");
        }
        UserLog log = new UserLog();
        log.setUserId(userId);
        log.setProductId(productId);
        log.setActionType(5);   // 评分
        log.setRating(rating);
        userLogMapper.insert(log);
    }

    @Override
    public int getUserLogCount(Long userId) {
        QueryWrapper<UserLog> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        Long count = userLogMapper.selectCount(queryWrapper);
        return count.intValue();    // ← 改成这样
    }
}