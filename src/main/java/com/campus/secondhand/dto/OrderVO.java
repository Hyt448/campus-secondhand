package com.campus.secondhand.dto;

import com.campus.secondhand.entity.Orders;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderVO extends Orders {
    private String productName;
    private String imgUrls;
    private String shopName;
}
