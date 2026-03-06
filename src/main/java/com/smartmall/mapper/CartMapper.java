package com.smartmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmall.entity.Cart;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CartMapper extends BaseMapper<Cart> {
}