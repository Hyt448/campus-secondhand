package com.campus.secondhand.dto;

import lombok.Data;

import java.util.List;

@Data
public class CheckoutDTO {
    private Long buyerId;
    private Integer usePoints;
    private List<Long> cartIds;
}
