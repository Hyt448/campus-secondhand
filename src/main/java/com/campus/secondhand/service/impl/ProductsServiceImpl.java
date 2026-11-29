package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.dto.ProductVO;
import com.campus.secondhand.entity.Products;
import com.campus.secondhand.mapper.ProductsMapper;
import com.campus.secondhand.service.ProductsService;
import org.springframework.stereotype.Service;

@Service
public class ProductsServiceImpl extends ServiceImpl<ProductsMapper, Products> implements ProductsService {

    @Override
    public IPage<ProductVO> pageWithRating(Page<ProductVO> page, String productName, Long categoryId) {
        return baseMapper.pageWithRating(page, productName, categoryId);
    }
}
