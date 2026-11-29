package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.secondhand.dto.ProductVO;
import com.campus.secondhand.entity.Products;

public interface ProductsService extends IService<Products> {

    IPage<ProductVO> pageWithRating(Page<ProductVO> page, String productName, Long categoryId);
}
