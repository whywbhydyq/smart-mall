package com.smartmall.service;

import com.smartmall.entity.Category;

import java.util.List;
import java.util.Map;

/**
 * 分类业务接口
 */
public interface CategoryService {

    /**
     * 获取树形分类列表
     *
     * 返回格式示例：
     * [
     *   {
     *     "id": 1, "name": "手机数码", "parentId": 0,
     *     "children": [
     *       {"id": 4, "name": "手机", "parentId": 1, "children": []},
     *       {"id": 5, "name": "手机配件", "parentId": 1, "children": []}
     *     ]
     *   },
     *   {
     *     "id": 2, "name": "电脑办公", "parentId": 0,
     *     "children": [...]
     *   }
     * ]
     */
    List<Map<String, Object>> getTreeList();

    /**
     * 获取所有分类（平铺列表，不分层级）
     */
    List<Category> getAllList();

    /**
     * 根据父分类ID获取子分类列表
     */
    List<Category> getByParentId(Long parentId);
}