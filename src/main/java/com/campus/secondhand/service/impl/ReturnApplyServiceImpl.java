package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Escrow;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.entity.Products;
import com.campus.secondhand.entity.ReturnApply;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.entity.Wallets;
import com.campus.secondhand.mapper.ReturnApplyMapper;
import com.campus.secondhand.service.EscrowService;
import com.campus.secondhand.service.OrdersService;
import com.campus.secondhand.service.ProductsService;
import com.campus.secondhand.service.ReturnApplyService;
import com.campus.secondhand.service.UsersService;
import com.campus.secondhand.service.WalletsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class ReturnApplyServiceImpl extends ServiceImpl<ReturnApplyMapper, ReturnApply> implements ReturnApplyService {

    private final OrdersService ordersService;
    private final UsersService usersService;
    private final ProductsService productsService;
    private final WalletsService walletsService;
    private final EscrowService escrowService;

    public ReturnApplyServiceImpl(OrdersService ordersService, UsersService usersService,
                                  ProductsService productsService, WalletsService walletsService,
                                  EscrowService escrowService) {
        this.ordersService = ordersService;
        this.usersService = usersService;
        this.productsService = productsService;
        this.walletsService = walletsService;
        this.escrowService = escrowService;
    }

    @Override
    @Transactional
    public Result apply(Long orderId, String reason) {
        if (orderId == null) {
            return Result.fail("缺少订单id");
        }
        Orders order = ordersService.getById(orderId);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (order.getStatus() == null || order.getStatus() != 2) {
            return Result.fail("仅已完成订单可申请退货");
        }
        LocalDateTime confirmTime = order.getConfirmTime();
        if (confirmTime == null || Duration.between(confirmTime, LocalDateTime.now()).toHours() >= 24) {
            return Result.fail("超过收货后24小时，不能申请退货");
        }
        LambdaQueryWrapper<ReturnApply> rw = new LambdaQueryWrapper<>();
        rw.eq(ReturnApply::getOrderId, orderId).eq(ReturnApply::getStatus, 0);
        if (count(rw) > 0) {
            return Result.fail("该订单已有待审核的退货申请");
        }

        ReturnApply apply = new ReturnApply();
        apply.setOrderId(orderId);
        apply.setReason(reason);
        apply.setStatus(0);
        apply.setApplyTime(LocalDateTime.now());
        save(apply);

        order.setStatus(3);
        order.setUpdateTime(LocalDateTime.now());
        ordersService.updateById(order);
        return Result.ok("退货申请已提交，等待商家审核");
    }

    @Override
    @Transactional
    public Result audit(Long id, Integer pass) {
        ReturnApply apply = getById(id);
        if (apply == null) {
            return Result.fail("退货申请不存在");
        }
        if (apply.getStatus() == null || apply.getStatus() != 0) {
            return Result.fail("该申请已审核过");
        }
        Orders order = ordersService.getById(apply.getOrderId());
        if (order == null) {
            return Result.fail("订单不存在");
        }

        boolean approve = pass != null && pass == 1;
        LocalDateTime now = LocalDateTime.now();
        apply.setAuditTime(now);

        if (approve) {
            Users buyer = usersService.getById(order.getBuyerId());
            Users merchant = usersService.getById(order.getMerchantId());

            BigDecimal realPay = order.getRealPay();
            int usePoints = order.getUsePoints() == null ? 0 : order.getUsePoints();
            // 商家结算时实收 = 总价 - 手续费（含平台补贴部分），退款时按实收全额扣回，平台收回补贴
            BigDecimal merchantReceived = order.getTotalAmount();
            LambdaQueryWrapper<Escrow> ew = new LambdaQueryWrapper<>();
            ew.eq(Escrow::getOrderId, order.getId());
            Escrow escrow = escrowService.getOne(ew);
            if (escrow != null && escrow.getFee() != null) {
                merchantReceived = order.getTotalAmount().subtract(escrow.getFee());
            }
            if (buyer != null) {
                BigDecimal buyerBalance = buyer.getWalletBalance() == null ? BigDecimal.ZERO : buyer.getWalletBalance();
                buyer.setWalletBalance(buyerBalance.add(realPay));
                // 积分退回用户账户
                buyer.setPoints((buyer.getPoints() == null ? 0 : buyer.getPoints()) + usePoints);
                buyer.setUpdateTime(now);
                usersService.updateById(buyer);
            }
            if (merchant != null) {
                BigDecimal merchantBalance = merchant.getWalletBalance() == null ? BigDecimal.ZERO : merchant.getWalletBalance();
                merchant.setWalletBalance(merchantBalance.compareTo(merchantReceived) >= 0
                        ? merchantBalance.subtract(merchantReceived) : BigDecimal.ZERO);
                merchant.setUpdateTime(now);
                usersService.updateById(merchant);
            }

            Wallets buyerWallet = new Wallets();
            buyerWallet.setUserId(order.getBuyerId());
            buyerWallet.setType(3);
            buyerWallet.setChangeAmount(realPay);
            buyerWallet.setRemark("订单" + order.getOrderNo() + "退货退款"
                    + (usePoints > 0 ? "（退还抵扣积分" + usePoints + "分）" : ""));
            buyerWallet.setCreateTime(now);
            walletsService.save(buyerWallet);

            Wallets merchantWallet = new Wallets();
            merchantWallet.setUserId(order.getMerchantId());
            merchantWallet.setType(3);
            merchantWallet.setChangeAmount(merchantReceived.negate());
            merchantWallet.setRemark("订单" + order.getOrderNo() + "退货退款扣款"
                    + (usePoints > 0 ? "（平台收回补贴）" : ""));
            merchantWallet.setCreateTime(now);
            walletsService.save(merchantWallet);

            Products product = productsService.getById(order.getProductId());
            if (product != null) {
                product.setStock((product.getStock() == null ? 0 : product.getStock()) + order.getProductNum());
                if (product.getStatus() != null && product.getStatus() == 2) {
                    product.setStatus(1);
                }
                productsService.updateById(product);
            }

            order.setStatus(4);
            apply.setStatus(1);
        } else {
            order.setStatus(2);
            apply.setStatus(2);
        }
        order.setUpdateTime(now);
        ordersService.updateById(order);
        updateById(apply);
        return Result.ok(approve ? "退货审核通过，已退款并恢复库存" : "已拒绝退货申请");
    }
}
