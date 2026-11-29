package com.campus.secondhand.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.service.OrdersService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OrderAutoConfirmTask {

    private final OrdersService ordersService;

    public OrderAutoConfirmTask(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    // 每小时检查：待收货超过7天的订单自动确认结算
    @Scheduled(fixedDelay = 3600000)
    public void autoConfirm() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(7);
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Orders::getStatus, 1).le(Orders::getCreateTime, deadline);
        List<Orders> orders = ordersService.list(wrapper);
        int count = 0;
        for (Orders order : orders) {
            Result result = ordersService.confirm(order.getId(), true);
            if (result.getCode() == 200) {
                count++;
            }
        }
        if (count > 0) {
            System.out.println("已自动确认 " + count + " 笔超7天订单");
        }
    }
}
