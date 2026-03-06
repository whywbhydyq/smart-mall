package com.smartmall.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartmall.dto.ProductDTO;
import com.smartmall.entity.Product;
import com.smartmall.mapper.CategoryMapper;
import com.smartmall.mapper.ProductMapper;
import com.smartmall.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.smartmall.utils.RedisUtils;
import java.util.List;

/**
 * 商品业务实现类
 *
 * 分页查询的原理（对应你数据结构课学的知识）：
 * 假设有100条商品，每页10条，查第3页：
 * SQL: SELECT * FROM product LIMIT 20, 10
 * 意思是：跳过前20条，取10条。
 * MyBatis-Plus 的 Page 对象帮我们自动计算 LIMIT 的参数。
 */
@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private RedisUtils redisUtils;

    /**
     * 前台商品列表（只看上架的）
     *
     * QueryWrapper 链式调用就像拼 SQL：
     * eq("status", 1)       →  WHERE status = 1
     * like("name", "手机")  →  AND name LIKE '%手机%'
     * eq("category_id", 4)  →  AND category_id = 4
     * orderByDesc("sales")  →  ORDER BY sales DESC
     */
    @Override
    public Page<Product> getProductList(Integer pageNum, Integer pageSize,
                                        String keyword, Long categoryId) {
        // 创建分页对象：第pageNum页，每页pageSize条
        Page<Product> page = new Page<>(pageNum, pageSize);

        // 构建查询条件
        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();
        // 只查上架商品
        queryWrapper.eq("status", 1);

        // 如果传了关键词，按商品名模糊搜索
        if (StrUtil.isNotBlank(keyword)) {
            queryWrapper.like("name", keyword);
        }

        // 如果传了分类ID，筛选该分类下的商品
        if (categoryId != null) {
            // 需要同时查该分类及其子分类下的商品
            // 简化处理：直接用传入的 categoryId 查询
            queryWrapper.eq("category_id", categoryId);
        }

        // 按销量降序排列（卖得多的排前面）
        queryWrapper.orderByDesc("sales");

        // 执行分页查询
        return productMapper.selectPage(page, queryWrapper);
    }

    /**
     * 商品详情（带缓存）
     *
     * 缓存策略：
     *   先查 Redis → 有就直接返回（缓存命中 Cache Hit）
     *   没有 → 查 MySQL → 存入 Redis → 返回（缓存未命中 Cache Miss）
     *
     * 这就是经典的 Cache-Aside（旁路缓存）模式，
     * 也叫 Lazy Loading（懒加载）—— 数据被请求时才加载到缓存。
     *
     * 为什么用这个模式？
     *   1. 实现简单，容易理解
     *   2. 只缓存被访问过的数据，不浪费内存
     *   3. 适合读多写少的场景（商品详情就是典型的读多写少）
     */
    @Override
    public Product getProductDetail(Long id) {
        // 1. 先查缓存
        String cacheKey = RedisUtils.KEY_PRODUCT_DETAIL + id;
        Object cached = redisUtils.get(cacheKey);
        if (cached != null) {
            System.out.println("[Cache HIT] 商品详情 id=" + id);
            return (Product) cached;
        }

        // 2. 缓存未命中，查数据库
        System.out.println("[Cache MISS] 商品详情 id=" + id + "，从MySQL查询");
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        if (product.getStatus() == 0) {
            throw new RuntimeException("商品已下架");
        }

        // 3. 存入缓存，10分钟过期
        redisUtils.set(cacheKey, product, 10, java.util.concurrent.TimeUnit.MINUTES);

        return product;
    }

    /**
     * 热门商品（带缓存）
     *
     * 热门商品全站共享同一份数据，是缓存收益最高的场景。
     * 假设每秒100个用户访问首页，没有缓存就是每秒100次SQL查询。
     * 有了缓存，30分钟内只查1次SQL，其他都从内存返回。
     */
    @Override
    @SuppressWarnings("unchecked")
    public List<Product> getHotProducts(Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        // 1. 先查缓存
        String cacheKey = RedisUtils.KEY_HOT_PRODUCTS + ":" + limit;
        Object cached = redisUtils.get(cacheKey);
        if (cached != null) {
            System.out.println("[Cache HIT] 热门商品 limit=" + limit);
            return (List<Product>) cached;
        }

        // 2. 缓存未命中，查数据库
        System.out.println("[Cache MISS] 热门商品，从MySQL查询");
        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("status", 1);
        queryWrapper.orderByDesc("sales");
        queryWrapper.last("LIMIT " + limit);
        List<Product> products = productMapper.selectList(queryWrapper);

        // 3. 存入缓存，30分钟过期
        redisUtils.set(cacheKey, products, 30, java.util.concurrent.TimeUnit.MINUTES);

        return products;
    }

    // ==================== 管理员功能 ====================

    /**
     * 后台商品列表（所有状态都查）
     */
    @Override
    public Page<Product> getAdminProductList(Integer pageNum, Integer pageSize,
                                             String keyword, Long categoryId) {
        Page<Product> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Product> queryWrapper = new QueryWrapper<>();

        if (StrUtil.isNotBlank(keyword)) {
            queryWrapper.like("name", keyword);
        }
        if (categoryId != null) {
            queryWrapper.eq("category_id", categoryId);
        }
        queryWrapper.orderByDesc("create_time"); // 后台按创建时间倒序

        return productMapper.selectPage(page, queryWrapper);
    }

    /**
     * 添加商品
     */
    @Override
    public Product addProduct(ProductDTO productDTO) {
        // 参数校验
        if (StrUtil.isBlank(productDTO.getName())) {
            throw new RuntimeException("商品名称不能为空");
        }
        if (productDTO.getPrice() == null) {
            throw new RuntimeException("商品价格不能为空");
        }
        if (productDTO.getCategoryId() == null) {
            throw new RuntimeException("请选择商品分类");
        }
        if (productDTO.getStock() == null || productDTO.getStock() < 0) {
            throw new RuntimeException("库存数量不能为负数");
        }

        // 验证分类是否存在
        if (categoryMapper.selectById(productDTO.getCategoryId()) == null) {
            throw new RuntimeException("所选分类不存在");
        }

        // 构建商品对象
        Product product = new Product();
        product.setName(productDTO.getName());
        product.setCategoryId(productDTO.getCategoryId());
        product.setPrice(productDTO.getPrice());
        product.setOriginalPrice(productDTO.getOriginalPrice());
        product.setStock(productDTO.getStock() != null ? productDTO.getStock() : 0);
        product.setSales(0);   // 新商品销量为0
        product.setMainImage(productDTO.getMainImage());
        product.setImages(productDTO.getImages());
        product.setDescription(productDTO.getDescription());
        product.setStatus(productDTO.getStatus() != null ? productDTO.getStatus() : 1); // 默认上架

        productMapper.insert(product);
        return product;
    }

    /**
     * 修改商品
     */
    @Override
    public Product updateProduct(ProductDTO productDTO) {
        if (productDTO.getId() == null) {
            throw new RuntimeException("商品ID不能为空");
        }

        // 检查商品是否存在
        Product existProduct = productMapper.selectById(productDTO.getId());
        if (existProduct == null) {
            throw new RuntimeException("商品不存在");
        }

        // 只更新前端传了值的字段（不为null的字段）
        if (StrUtil.isNotBlank(productDTO.getName())) {
            existProduct.setName(productDTO.getName());
        }
        if (productDTO.getCategoryId() != null) {
            existProduct.setCategoryId(productDTO.getCategoryId());
        }
        if (productDTO.getPrice() != null) {
            existProduct.setPrice(productDTO.getPrice());
        }
        if (productDTO.getOriginalPrice() != null) {
            existProduct.setOriginalPrice(productDTO.getOriginalPrice());
        }
        if (productDTO.getStock() != null) {
            existProduct.setStock(productDTO.getStock());
        }
        if (StrUtil.isNotBlank(productDTO.getMainImage())) {
            existProduct.setMainImage(productDTO.getMainImage());
        }
        if (productDTO.getImages() != null) {
            existProduct.setImages(productDTO.getImages());
        }
        if (productDTO.getDescription() != null) {
            existProduct.setDescription(productDTO.getDescription());
        }
        if (productDTO.getStatus() != null) {
            existProduct.setStatus(productDTO.getStatus());
        }

        productMapper.updateById(existProduct);

        // 清除该商品的缓存（数据变了，旧缓存作废）
        redisUtils.delete(RedisUtils.KEY_PRODUCT_DETAIL + existProduct.getId());
        // 热门列表也可能变了
        redisUtils.deleteByPrefix(RedisUtils.KEY_HOT_PRODUCTS);

        return existProduct;
    }

    /**
     * 删除商品
     */
    @Override
    public void deleteProduct(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        productMapper.deleteById(id);

        // 清除缓存
        redisUtils.delete(RedisUtils.KEY_PRODUCT_DETAIL + id);
        redisUtils.deleteByPrefix(RedisUtils.KEY_HOT_PRODUCTS);
    }

    /**
     * 上架/下架
     */
    @Override
    public void updateProductStatus(Long id, Integer status) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        product.setStatus(status);
        productMapper.updateById(product);

        // 清除缓存
        redisUtils.delete(RedisUtils.KEY_PRODUCT_DETAIL + id);
        redisUtils.deleteByPrefix(RedisUtils.KEY_HOT_PRODUCTS);
    }
}