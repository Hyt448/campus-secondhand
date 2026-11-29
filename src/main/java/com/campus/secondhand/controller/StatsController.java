package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Complaint;
import com.campus.secondhand.entity.Escrow;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.entity.Products;
import com.campus.secondhand.entity.ReturnApply;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.mapper.CommentMapper;
import com.campus.secondhand.mapper.ComplaintMapper;
import com.campus.secondhand.service.EscrowService;
import com.campus.secondhand.service.OrdersService;
import com.campus.secondhand.service.ProductsService;
import com.campus.secondhand.service.ReturnApplyService;
import com.campus.secondhand.service.UsersService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final UsersService usersService;
    private final ProductsService productsService;
    private final OrdersService ordersService;
    private final EscrowService escrowService;
    private final ReturnApplyService returnApplyService;
    private final CommentMapper commentMapper;
    private final ComplaintMapper complaintMapper;

    public StatsController(UsersService usersService, ProductsService productsService,
                           OrdersService ordersService, EscrowService escrowService,
                           ReturnApplyService returnApplyService, CommentMapper commentMapper,
                           ComplaintMapper complaintMapper) {
        this.usersService = usersService;
        this.productsService = productsService;
        this.ordersService = ordersService;
        this.escrowService = escrowService;
        this.returnApplyService = returnApplyService;
        this.commentMapper = commentMapper;
        this.complaintMapper = complaintMapper;
    }

    @GetMapping
    public Result stats() {
        Map<String, Object> data = new HashMap<>();
        data.put("userCount", usersService.count());
        data.put("pendingUserCount", usersService.count(new LambdaQueryWrapper<Users>().eq(Users::getAuditStatus, 0)));
        data.put("merchantCount", usersService.count(new LambdaQueryWrapper<Users>().eq(Users::getRole, 3)));
        data.put("productCount", productsService.count());
        data.put("onSaleCount", productsService.count(new LambdaQueryWrapper<Products>()
                .eq(Products::getAuditStatus, 1).eq(Products::getStatus, 1)));
        data.put("pendingProductCount", productsService.count(new LambdaQueryWrapper<Products>()
                .eq(Products::getAuditStatus, 0)));
        data.put("orderCount", ordersService.count());
        data.put("pendingReturnCount", returnApplyService.count(new LambdaQueryWrapper<ReturnApply>()
                .eq(ReturnApply::getStatus, 0)));
        data.put("pendingComplaintCount", complaintMapper.selectCount(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, 0)));

        BigDecimal settledAmount = BigDecimal.ZERO;
        BigDecimal settledFee = BigDecimal.ZERO;
        for (Escrow escrow : escrowService.list(new LambdaQueryWrapper<Escrow>().eq(Escrow::getStatus, 1))) {
            settledAmount = settledAmount.add(escrow.getAmount() == null ? BigDecimal.ZERO : escrow.getAmount());
            settledFee = settledFee.add(escrow.getFee() == null ? BigDecimal.ZERO : escrow.getFee());
        }
        data.put("settledAmount", settledAmount);
        data.put("settledFee", settledFee);
        return Result.ok(data);
    }

    // 商家统计报表：近N天每个商家的订单量/差评数/违规次数/投诉次数及内容（管理员定期审核用）
    @GetMapping("/merchantReport")
    public List<Map<String, Object>> merchantReport(@RequestParam(defaultValue = "30") int days,
                                                    @RequestParam(required = false) Long id) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        LambdaQueryWrapper<Users> uw = new LambdaQueryWrapper<>();
        uw.eq(Users::getRole, 3).eq(Users::getAuditStatus, 1);
        if (id != null) {
            uw.eq(Users::getId, id);
        }
        uw.orderByAsc(Users::getId);
        List<Users> merchants = usersService.list(uw);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Users m : merchants) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", m.getId());
            row.put("name", m.getName());
            row.put("username", m.getUsername());
            row.put("shopName", m.getShopName());
            row.put("merchantLevel", m.getMerchantLevel());
            row.put("merchantRate", m.getMerchantRate());
            row.put("shopStatus", m.getShopStatus());
            row.put("banPublishUntil", m.getBanPublishUntil());
            row.put("forceCloseUntil", m.getForceCloseUntil());

            long orderCount = ordersService.count(new LambdaQueryWrapper<Orders>()
                    .eq(Orders::getMerchantId, m.getId()).ge(Orders::getCreateTime, cutoff));
            long returnCount = ordersService.count(new LambdaQueryWrapper<Orders>()
                    .eq(Orders::getMerchantId, m.getId())
                    .eq(Orders::getStatus, 4)
                    .ge(Orders::getCreateTime, cutoff));
            row.put("orderCount", orderCount);
            row.put("badReviewCount", commentMapper.countBadReviews30(m.getId(), days));
            row.put("violationCount", productsService.count(new LambdaQueryWrapper<Products>()
                    .eq(Products::getMerchantId, m.getId())
                    .eq(Products::getAuditStatus, 2)
                    .ge(Products::getUpdateTime, cutoff)));
            long complaintCount = complaintMapper.selectCount(new LambdaQueryWrapper<Complaint>()
                    .eq(Complaint::getMerchantId, m.getId())
                    .eq(Complaint::getStatus, 1)
                    .and(w -> w.eq(Complaint::getConfirmStatus, 1)
                            .or(n -> n.isNull(Complaint::getConfirmStatus).and(x -> x.eq(Complaint::getExpired, 1))))
                    .and(w -> w.isNull(Complaint::getReportStatus).or().ne(Complaint::getReportStatus, 1))
                    .ge(Complaint::getCreateTime, cutoff));
            row.put("complaintCount", complaintCount);
            row.put("complaintRate", rate(complaintCount, orderCount));
            row.put("returnRate", rate(returnCount, orderCount));
            row.put("complaints", complaintMapper.listByMerchant(m.getId(), days));

            Double avg = commentMapper.avgMerchantScore30(m.getId(), days);
            long commentCount = commentMapper.countMerchantScore30(m.getId(), days);
            row.put("avgScore", avg == null ? 0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
            row.put("rating", avg == null ? 0 : BigDecimal.valueOf(avg / 5.0 * 100).setScale(1, RoundingMode.HALF_UP));
            row.put("commentCount", commentCount);
            rows.add(row);
        }
        return rows;
    }

    // 百分比，保留1位小数（与买家拉黑的恶意投诉率/退货率一致）
    private static double rate(long part, long total) {
        return total > 0 ? Math.round(part * 1000.0 / total) / 10.0 : 0;
    }
}
