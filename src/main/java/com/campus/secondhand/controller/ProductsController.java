package com.campus.secondhand.controller;

import com.campus.secondhand.dto.ProductVO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Products;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.mapper.CommentMapper;
import com.campus.secondhand.service.ProductsService;
import com.campus.secondhand.service.UsersService;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

@RestController
@RequestMapping("/api/products")
public class ProductsController {

    private final ProductsService productsService;
    private final UsersService usersService;
    private final CommentMapper commentMapper;

    public ProductsController(ProductsService productsService, UsersService usersService, CommentMapper commentMapper) {
        this.productsService = productsService;
        this.usersService = usersService;
        this.commentMapper = commentMapper;
    }

    // 查询商品（可选筛选：merchantId / auditStatus / status / productName模糊）
    @GetMapping("/list")
    public List<Products> list(@RequestParam(required = false) Long merchantId,
                               @RequestParam(required = false) Integer auditStatus,
                               @RequestParam(required = false) Integer status,
                               @RequestParam(required = false) String productName) {
        LambdaQueryWrapper<Products> wrapper = new LambdaQueryWrapper<>();
        if (merchantId != null) {
            wrapper.eq(Products::getMerchantId, merchantId);
        }
        if (auditStatus != null) {
            wrapper.eq(Products::getAuditStatus, auditStatus);
        }
        if (status != null) {
            wrapper.eq(Products::getStatus, status);
        }
        if (productName != null && !productName.isEmpty()) {
            wrapper.like(Products::getProductName, productName);
        }
        wrapper.orderByDesc(Products::getCreateTime);
        return productsService.list(wrapper);
    }

    // 根据id查询单个商品
    @GetMapping("/{id}")
    public Products getById(@PathVariable Long id) {
        return productsService.getById(id);
    }

    // 新增商品（旧接口，保留）
    @PostMapping("/add")
    public boolean add(@RequestBody Products products) {
        return productsService.save(products);
    }

    // 商家发布商品：进入待审核状态
    @PostMapping("/publish")
    public Result publish(@RequestBody Products products) {
        if (products.getMerchantId() == null) {
            return Result.fail("缺少商家id");
        }
        Users merchant = usersService.getById(products.getMerchantId());
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        if (merchant.getBanPublishUntil() != null && merchant.getBanPublishUntil().isAfter(LocalDateTime.now())) {
            return Result.fail("该店铺因违规被禁止发布商品，解禁时间: "
                    + merchant.getBanPublishUntil().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        }
        if (products.getProductName() == null || products.getProductName().isBlank()) {
            return Result.fail("商品名称不能为空");
        }
        if (products.getDiscountPrice() == null || products.getDiscountPrice().compareTo(BigDecimal.ZERO) <= 0) {
            return Result.fail("商品价格必须大于0");
        }
        if (products.getStock() == null || products.getStock() < 1) {
            return Result.fail("商品数量至少为1");
        }
        LocalDateTime now = LocalDateTime.now();
        products.setId(null);
        products.setAuditStatus(0);
        products.setStatus(0);
        products.setSales(products.getSales() == null ? 0 : products.getSales());
        products.setCreateTime(now);
        products.setUpdateTime(now);
        productsService.save(products);
        return Result.ok("发布成功，等待管理员审核");
    }

    // 商家编辑商品：修改后重新进入待审核并下架，审核通过后自动上架
    @PutMapping("/merchantUpdate")
    public Result merchantUpdate(@RequestBody Products p) {
        if (p.getId() == null) {
            return Result.fail("缺少商品id");
        }
        Products old = productsService.getById(p.getId());
        if (old == null) {
            return Result.fail("商品不存在");
        }
        if (p.getProductName() == null || p.getProductName().isBlank()) {
            return Result.fail("商品名称不能为空");
        }
        if (p.getDiscountPrice() == null || p.getDiscountPrice().compareTo(BigDecimal.ZERO) <= 0) {
            return Result.fail("商品价格必须大于0");
        }
        if (p.getStock() == null || p.getStock() < 1) {
            return Result.fail("商品数量至少为1");
        }
        old.setProductName(p.getProductName());
        old.setCategoryId(p.getCategoryId());
        old.setOriginalPrice(p.getOriginalPrice());
        old.setDiscountPrice(p.getDiscountPrice());
        old.setSize(p.getSize());
        old.setOldDegree(p.getOldDegree());
        old.setStock(p.getStock());
        old.setAllowBargain(p.getAllowBargain());
        old.setDescription(p.getDescription());
        old.setImgUrls(p.getImgUrls());
        old.setAuditStatus(0);
        old.setStatus(0);
        old.setUpdateTime(LocalDateTime.now());
        productsService.updateById(old);
        return Result.ok("修改成功，商品已重新提交审核，审核通过后自动上架");
    }

    // 管理员审核商品：通过则上架
    @PutMapping("/audit/{id}")
    public Result audit(@PathVariable Long id, @RequestParam Integer pass) {
        Products products = productsService.getById(id);
        if (products == null) {
            return Result.fail("商品不存在");
        }
        if (pass != null && pass == 1) {
            products.setAuditStatus(1);
            products.setStatus(1);
            products.setUpdateTime(LocalDateTime.now());
            productsService.updateById(products);
            return Result.ok("审核通过，商品已上架");
        } else {
            products.setAuditStatus(2);
            products.setStatus(0);
            products.setUpdateTime(LocalDateTime.now());
            productsService.updateById(products);
            return Result.ok("已拒绝该商品");
        }
    }

    // 修改商品（包含商家商品下架功能：status改为0）
    @PutMapping("/update")
    public boolean update(@RequestBody Products products) {
        return productsService.updateById(products);
    }

    // 删除商品
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return productsService.removeById(id);
    }

    // 商品好评率聚合信息
    @GetMapping("/rating/{id}")
    public Map<String, Object> rating(@PathVariable Long id) {
        return ratingInfo(id);
    }

    private Map<String, Object> ratingInfo(Long productId) {
        Double avg = commentMapper.avgProductScore(productId);
        LambdaQueryWrapper<com.campus.secondhand.entity.Comment> cw = new LambdaQueryWrapper<>();
        cw.eq(com.campus.secondhand.entity.Comment::getProductId, productId);
        long count = commentMapper.selectCount(cw);
        Map<String, Object> info = new HashMap<>();
        info.put("avgScore", avg == null ? 0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        info.put("rating", avg == null ? 0 : BigDecimal.valueOf(avg / 5.0 * 100).setScale(1, RoundingMode.HALF_UP));
        info.put("commentCount", count);
        return info;
    }

    // 商品分页搜索（名称模糊/分类/排序：priceAsc priceDesc salesDesc ratingDesc）
    @GetMapping("/page")
    public Object productPage(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "5") Long size,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sortType) {

        if ("ratingDesc".equals(sortType)) {
            Page<ProductVO> pageParam = new Page<>(page, size);
            return productsService.pageWithRating(pageParam, productName, categoryId);
        }

        Page<Products> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Products> wrapper = new LambdaQueryWrapper<>();
        if (productName != null && !productName.isEmpty()) {
            wrapper.like(Products::getProductName, productName);
        }
        if (categoryId != null) {
            wrapper.eq(Products::getCategoryId, categoryId);
        }
        // 只查审核通过、上架的商品（前端展示用）
        wrapper.eq(Products::getAuditStatus, 1).eq(Products::getStatus, 1);

        if ("priceAsc".equals(sortType)) {
            wrapper.orderByAsc(Products::getDiscountPrice);
        } else if ("priceDesc".equals(sortType)) {
            wrapper.orderByDesc(Products::getDiscountPrice);
        } else if ("salesDesc".equals(sortType)) {
            wrapper.orderByDesc(Products::getSales);
        } else {
            wrapper.orderByDesc(Products::getCreateTime);
        }
        return productsService.page(pageParam, wrapper);
    }

    // 店铺维度展示：商家信息 + 在售商品 + 总销量
    @GetMapping("/shop/{merchantId}")
    public Result shop(@PathVariable Long merchantId) {
        Users merchant = usersService.getById(merchantId);
        if (merchant == null) {
            return Result.fail("商家不存在");
        }
        LambdaQueryWrapper<Products> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Products::getMerchantId, merchantId)
                .eq(Products::getAuditStatus, 1)
                .eq(Products::getStatus, 1)
                .orderByDesc(Products::getCreateTime);
        List<Products> products = productsService.list(wrapper);
        long totalSales = products.stream().mapToLong(p -> p.getSales() == null ? 0 : p.getSales()).sum();

        Map<String, Object> data = new HashMap<>();
        merchant.setPassword(null);
        data.put("shop", merchant);
        data.put("products", products);
        data.put("totalSales", totalSales);
        data.put("shopRating", merchantRating(merchantId));
        return Result.ok(data);
    }

    private Map<String, Object> merchantRating(Long merchantId) {
        Double avg = commentMapper.avgMerchantScore(merchantId);
        Map<String, Object> info = new HashMap<>();
        info.put("avgScore", avg == null ? 0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        info.put("rating", avg == null ? 0 : BigDecimal.valueOf(avg / 5.0 * 100).setScale(1, RoundingMode.HALF_UP));
        return info;
    }

    @PutMapping("/off/{id}")
    public Map<String, Object> offShelve(@PathVariable Long id) {
        Products products = productsService.getById(id);
        Map<String, Object> res = new HashMap<>();
        if (products == null) {
            res.put("code", 400);
            res.put("msg", "商品不存在");
            return res;
        }
        products.setStatus(0);
        products.setOffByShop(0);
        boolean ok = productsService.updateById(products);
        if (ok) {
            res.put("code", 200);
            res.put("msg", "下架成功");
        } else {
            res.put("code", 400);
            res.put("msg", "下架失败");
        }
        return res;
    }

    @PutMapping("/on/{id}")
    public Map<String, Object> onShelve(@PathVariable Long id) {
        Products products = productsService.getById(id);
        Map<String, Object> res = new HashMap<>();
        if (products == null) {
            res.put("code", 400);
            res.put("msg", "商品不存在");
            return res;
        }
        products.setStatus(1);
        products.setOffByShop(0);
        boolean ok = productsService.updateById(products);
        if (ok) {
            res.put("code", 200);
            res.put("msg", "上架成功");
        } else {
            res.put("code", 400);
            res.put("msg", "上架失败");
        }
        return res;
    }
}
