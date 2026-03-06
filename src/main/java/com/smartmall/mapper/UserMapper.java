package com.smartmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmall.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 Mapper 接口
 *
 * 继承 BaseMapper<User> 后，自动拥有以下方法（无需编写SQL）：
 * - insert(user)           插入一条记录
 * - deleteById(id)         根据ID删除
 * - updateById(user)       根据ID更新
 * - selectById(id)         根据ID查询
 * - selectList(wrapper)    条件查询列表
 * - selectPage(page, wrapper) 分页查询
 * ... 还有很多
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    // 暂时不需要写任何方法，BaseMapper 已经提供了常用的CRUD
}