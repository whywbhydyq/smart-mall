package com.smartmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户行为日志实体类 —— 对应 user_log 表
 *
 * ★ 这是推荐算法的数据源
 * 记录用户的每一次行为：浏览、收藏、加购、购买、评分
 */
@Data
@TableName("user_log")
public class UserLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long productId;

    /**
     * 行为类型:
     * 1-浏览  2-收藏  3-加购物车  4-购买  5-评分
     */
    private Integer actionType;

    /** 评分(1-5)，仅 actionType=5 时有值 */
    private Integer rating;

    /** 浏览时长(秒)，仅 actionType=1 时有值 */
    private Integer duration;

    private LocalDateTime createTime;
}