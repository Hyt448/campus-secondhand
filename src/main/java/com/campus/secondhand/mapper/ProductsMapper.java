package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.secondhand.dto.ProductVO;
import com.campus.secondhand.entity.Products;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductsMapper extends BaseMapper<Products> {

    IPage<ProductVO> pageWithRating(Page<ProductVO> page,
                                    @Param("productName") String productName,
                                    @Param("categoryId") Long categoryId);
}
