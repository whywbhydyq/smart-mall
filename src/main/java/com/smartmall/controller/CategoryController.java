package com.smartmall.controller;

import com.smartmall.common.Result;
import com.smartmall.entity.Category;
import com.smartmall.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 分类控制器
 *
 * 所有接口都不需要登录（在 WebMvcConfig 的白名单中）
 */
@RestController
@RequestMapping("/api/category")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 获取树形分类列表
     *
     * GET http://localhost:8080/api/category/tree
     */
    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> getTreeList() {
        List<Map<String, Object>> treeList = categoryService.getTreeList();
        return Result.success(treeList);
    }

    /**
     * 获取所有分类（平铺列表）
     *
     * GET http://localhost:8080/api/category/list
     */
    @GetMapping("/list")
    public Result<List<Category>> getAllList() {
        List<Category> list = categoryService.getAllList();
        return Result.success(list);
    }

    /**
     * 获取某个分类下的子分类
     *
     * GET http://localhost:8080/api/category/children/1
     */
    @GetMapping("/children/{parentId}")
    public Result<List<Category>> getChildren(@PathVariable Long parentId) {
        List<Category> children = categoryService.getByParentId(parentId);
        return Result.success(children);
    }
}