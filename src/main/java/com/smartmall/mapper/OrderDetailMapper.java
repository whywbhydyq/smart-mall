package com.smartmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmall.entity.OrderDetail;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderDetailMapper extends BaseMapper<OrderDetail> {
}