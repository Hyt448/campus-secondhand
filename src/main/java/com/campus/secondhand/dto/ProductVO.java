package com.campus.secondhand.dto;

import com.campus.secondhand.entity.Products;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProductVO extends Products {
    private Double rating;
    private Long commentCount;
}
