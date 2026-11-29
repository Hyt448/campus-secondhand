package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("products")
public class Products {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long merchantId;
    private String productName;
    private Long categoryId;
    private BigDecimal originalPrice;
    private BigDecimal discountPrice;
    private String size;
    private String imgUrls;
    private String description;
    private Integer allowBargain;
    private Integer stock;
    private String oldDegree;
    private Integer sales;
    private Integer auditStatus;
    private Integer status;
    private Integer offByShop;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
