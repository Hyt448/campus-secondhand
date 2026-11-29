package com.campus.secondhand.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.secondhand.dto.CheckoutDTO;
import com.campus.secondhand.dto.OrderVO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Orders;

import java.util.List;

public interface OrdersService extends IService<Orders> {

    Result checkout(CheckoutDTO dto);

    Result confirm(Long orderId, boolean auto);

    List<OrderVO> listWithProduct(Long buyerId, Long merchantId);
}
