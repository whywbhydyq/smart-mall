package com.smartmall.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.dto.ProductDTO;
import com.smartmall.entity.Product;

import java.util.List;

/**
 * 商品业务接口
 */
public interface ProductService {

    /**
     * 分页查询商品列表（前台，只查上架商品）
     *
     * @param pageNum    第几页（从1开始）
     * @param pageSize   每页几条
     * @param keyword    搜索关键词（可选，按商品名模糊搜索）
     * @param categoryId 分类ID（可选，筛选某个分类下的商品）
     * @return 分页结果
     */
    Page<Product> getProductList(Integer pageNum, Integer pageSize,
                                 String keyword, Long categoryId);

    /**
     * 获取商品详情
     */
    Product getProductDetail(Long id);

    /**
     * 获取热门商品（按销量排序，取前N个）
     */
    List<Product> getHotProducts(Integer limit);

    // ==================== 以下是管理员功能 ====================

    /**
     * 分页查询商品列表（后台，查所有状态的商品）
     */
    Page<Product> getAdminProductList(Integer pageNum, Integer pageSize,
                                      String keyword, Long categoryId);

    /**
     * 添加商品
     */
    Product addProduct(ProductDTO productDTO);

    /**
     * 修改商品
     */
    Product updateProduct(ProductDTO productDTO);

    /**
     * 删除商品
     */
    void deleteProduct(Long id);

    /**
     * 上架/下架商品
     *
     * @param id     商品ID
     * @param status 0-下架 1-上架
     */
    void updateProductStatus(Long id, Integer status);
}