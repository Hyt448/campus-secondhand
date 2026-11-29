package com.campus.secondhand.controller;

import com.campus.secondhand.dto.CheckoutDTO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.service.OrdersService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrdersController {

    private final OrdersService ordersService;

    public OrdersController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    @GetMapping("/list")
    public List<Orders> list() {
        return ordersService.list();
    }

    @GetMapping("/{id}")
    public Orders getById(@PathVariable Long id) {
        return ordersService.getById(id);
    }

    @PostMapping("/add")
    public boolean add(@RequestBody Orders orders) {
        return ordersService.save(orders);
    }

    @PutMapping("/update")
    public boolean update(@RequestBody Orders orders) {
        return ordersService.updateById(orders);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return ordersService.removeById(id);
    }

    /**
     * 根据用户id查询该用户全部订单（联查商品名/图片/店铺名）
     */
    @GetMapping("/listByBuyerId")
    public List<com.campus.secondhand.dto.OrderVO> listByBuyerId(@RequestParam Long buyerId) {
        return ordersService.listWithProduct(buyerId, null);
    }

    /**
     * 根据商家id查询该商家全部订单（联查商品名/图片/店铺名）
     */
    @GetMapping("/listByMerchantId")
    public List<com.campus.secondhand.dto.OrderVO> listByMerchantId(@RequestParam Long merchantId) {
        return ordersService.listWithProduct(null, merchantId);
    }

    /**
     * 一键下单：购物车结算，扣钱包、扣库存、货款进中间账户
     * body: {"buyerId":1,"usePoints":100,"cartIds":[1,2]}  cartIds 可省略=结算全部购物车
     */
    @PostMapping("/checkout")
    public Result checkout(@RequestBody CheckoutDTO dto) {
        return ordersService.checkout(dto);
    }

    /**
     * 确认收货：结算中间账户给商家（按等级费率扣手续费）、买家得积分
     */
    @PostMapping("/confirm/{id}")
    public Result confirm(@PathVariable Long id) {
        return ordersService.confirm(id, false);
    }
}
