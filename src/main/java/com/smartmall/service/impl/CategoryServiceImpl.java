package com.smartmall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartmall.entity.Category;
import com.smartmall.mapper.CategoryMapper;
import com.smartmall.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类业务实现类
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryMapper categoryMapper;

    /**
     * 获取树形分类列表
     *
     * 算法思路（你数据结构课学过的"树的构建"）：
     * 1. 一次性查出所有分类
     * 2. 找出所有顶级分类（parentId = 0）
     * 3. 对每个顶级分类，递归找它的子分类
     *
     * 时间复杂度：O(n²)，n是分类总数。分类数通常很少（几十个），完全够用。
     */
    @Override
    public List<Map<String, Object>> getTreeList() {
        // 查出所有分类，按 sort_order 升序排列
        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("sort_order");
        List<Category> allCategories = categoryMapper.selectList(queryWrapper);

        // 找出顶级分类（parentId = 0），然后递归构建子树
        List<Map<String, Object>> treeList = new ArrayList<>();
        for (Category category : allCategories) {
            if (category.getParentId() == 0) {
                Map<String, Object> node = categoryToMap(category);
                // 递归查找子分类
                node.put("children", findChildren(category.getId(), allCategories));
                treeList.add(node);
            }
        }
        return treeList;
    }

    /**
     * 递归查找子分类
     *
     * @param parentId      父分类ID
     * @param allCategories 所有分类的列表
     * @return 子分类列表（每个子分类也可能有自己的子分类）
     */
    private List<Map<String, Object>> findChildren(Long parentId, List<Category> allCategories) {
        List<Map<String, Object>> children = new ArrayList<>();
        for (Category category : allCategories) {
            if (category.getParentId().equals(parentId)) {
                Map<String, Object> node = categoryToMap(category);
                // 递归：子分类也可能有子分类
                node.put("children", findChildren(category.getId(), allCategories));
                children.add(node);
            }
        }
        return children;
    }

    /**
     * 把 Category 对象转换成 Map（方便加 children 字段）
     */
    private Map<String, Object> categoryToMap(Category category) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", category.getId());
        map.put("name", category.getName());
        map.put("parentId", category.getParentId());
        map.put("sortOrder", category.getSortOrder());
        map.put("icon", category.getIcon());
        return map;
    }

    @Override
    public List<Category> getAllList() {
        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("sort_order");
        return categoryMapper.selectList(queryWrapper);
    }

    @Override
    public List<Category> getByParentId(Long parentId) {
        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("parent_id", parentId);
        queryWrapper.orderByAsc("sort_order");
        return categoryMapper.selectList(queryWrapper);
    }
}