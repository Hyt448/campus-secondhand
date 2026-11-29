package com.campus.secondhand.controller;


import com.campus.secondhand.dto.OrderVO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.ReturnApply;
import com.campus.secondhand.service.OrdersService;
import com.campus.secondhand.service.ReturnApplyService;

import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/returnApply")
public class ReturnApplyController {

    private final ReturnApplyService returnApplyService;
    private final OrdersService ordersService;

    public ReturnApplyController(ReturnApplyService returnApplyService, OrdersService ordersService) {
        this.returnApplyService = returnApplyService;
        this.ordersService = ordersService;
    }

    /**
     * 商家视角的退货申请列表（含订单信息）
     */
    @GetMapping("/listByMerchantId")
    public List<Map<String, Object>> listByMerchantId(@RequestParam Long merchantId) {
        List<OrderVO> orders = ordersService.listWithProduct(null, merchantId);
        if (orders.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> orderIds = orders.stream().map(OrderVO::getId).toList();
        Map<Long, OrderVO> orderMap = new HashMap<>();
        orders.forEach(o -> orderMap.put(o.getId(), o));

        List<ReturnApply> applies = returnApplyService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReturnApply>()
                        .in(ReturnApply::getOrderId, orderIds)
                        .orderByDesc(ReturnApply::getApplyTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (ReturnApply apply : applies) {
            Map<String, Object> item = new HashMap<>();
            item.put("apply", apply);
            item.put("order", orderMap.get(apply.getOrderId()));
            result.add(item);
        }
        return result;
    }

    @GetMapping("/list")
    public List<ReturnApply> list() {
        return returnApplyService.list();
    }

    // 某商家待审核退货申请数（商家端导航角标用）
    @GetMapping("/pendingCount")
    public long pendingCount(@RequestParam Long merchantId) {
        List<OrderVO> orders = ordersService.listWithProduct(null, merchantId);
        if (orders.isEmpty()) {
            return 0;
        }
        List<Long> orderIds = orders.stream().map(OrderVO::getId).toList();
        return returnApplyService.count(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReturnApply>()
                        .in(ReturnApply::getOrderId, orderIds)
                        .eq(ReturnApply::getStatus, 0));
    }

    @GetMapping("/{id}")
    public ReturnApply getById(@PathVariable Long id) {
        return returnApplyService.getById(id);
    }

    @PostMapping("/add")
    public boolean add(@RequestBody ReturnApply returnApply) {
        return returnApplyService.save(returnApply);
    }

    @PutMapping("/update")
    public boolean update(@RequestBody ReturnApply returnApply) {
        return returnApplyService.updateById(returnApply);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return returnApplyService.removeById(id);
    }

    /**
     * 买家申请退货：订单完成后24小时内
     * body: {"orderId":1,"reason":"商品有瑕疵"}
     */
    @PostMapping("/apply")
    public Result apply(@RequestBody Map<String, Object> body) {
        Long orderId = body.get("orderId") == null ? null : Long.valueOf(String.valueOf(body.get("orderId")));
        String reason = body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        return returnApplyService.apply(orderId, reason);
    }

    /**
     * 商家审核退货申请：pass=1通过退款 / 0拒绝
     * body: {"id":1,"pass":1}
     */
    @PostMapping("/audit")
    public Result audit(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        Integer pass = body.get("pass") == null ? null : Integer.valueOf(String.valueOf(body.get("pass")));
        return returnApplyService.audit(id, pass);
    }
}
