package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.dto.CheckoutDTO;
import com.campus.secondhand.dto.OrderVO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.*;
import com.campus.secondhand.mapper.BlacklistMapper;
import com.campus.secondhand.mapper.OrdersMapper;
import com.campus.secondhand.service.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrdersService {

    private final CartService cartService;
    private final ProductsService productsService;
    private final UsersService usersService;
    private final WalletsService walletsService;
    private final EscrowService escrowService;
    private final BlacklistMapper blacklistMapper;

    public OrdersServiceImpl(CartService cartService, ProductsService productsService,
                             UsersService usersService, WalletsService walletsService,
                             EscrowService escrowService, BlacklistMapper blacklistMapper) {
        this.cartService = cartService;
        this.productsService = productsService;
        this.usersService = usersService;
        this.walletsService = walletsService;
        this.escrowService = escrowService;
        this.blacklistMapper = blacklistMapper;
    }

    private record OrderItem(Cart cart, Products product) {}

    /** 下单结算：校验购物车商品/库存/黑名单/积分/余额后，逐商品生成订单、扣库存、写入托管资金、扣钱包并清购物车 */
    @Override
    @Transactional
    public Result checkout(CheckoutDTO dto) {
        // 1. 校验买家存在
        if (dto.getBuyerId() == null) {
            return Result.fail("缺少买家id");
        }
        Users buyer = usersService.getById(dto.getBuyerId());
        if (buyer == null) {
            return Result.fail("买家不存在");
        }

        // 2. 查询购物车（支持按勾选的购物车项结算）
        LambdaQueryWrapper<Cart> cw = new LambdaQueryWrapper<>();
        cw.eq(Cart::getUserId, dto.getBuyerId());
        if (dto.getCartIds() != null && !dto.getCartIds().isEmpty()) {
            cw.in(Cart::getId, dto.getCartIds());
        }
        List<Cart> carts = cartService.list(cw);
        if (carts.isEmpty()) {
            return Result.fail("购物车为空");
        }

        // 3. 逐项校验商品在售且库存充足，累计订单总额
        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Cart cart : carts) {
            Products p = productsService.getById(cart.getProductId());
            if (p == null) {
                return Result.fail("购物车中的商品不存在");
            }
            if (p.getAuditStatus() == null || p.getAuditStatus() != 1 || p.getStatus() == null || p.getStatus() != 1) {
                return Result.fail("商品【" + p.getProductName() + "】不在售");
            }
            if (p.getStock() == null || p.getStock() < cart.getNum()) {
                return Result.fail("商品【" + p.getProductName() + "】库存不足");
            }
            total = total.add(p.getDiscountPrice().multiply(BigDecimal.valueOf(cart.getNum())));
            items.add(new OrderItem(cart, p));
        }

        // 黑名单拦截：平台拉黑不能在全平台购买；商家拉黑不能买该店铺商品
        if (blacklistMapper.selectCount(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getBuyerId, dto.getBuyerId())
                .isNull(Blacklist::getMerchantId)) > 0) {
            return Result.fail("您已被平台拉黑，无法购买商品");
        }
        List<Long> merchantIds = items.stream().map(i -> i.product().getMerchantId()).distinct().toList();
        List<Blacklist> merchantBlacks = blacklistMapper.selectList(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getBuyerId, dto.getBuyerId())
                .in(Blacklist::getMerchantId, merchantIds));
        if (!merchantBlacks.isEmpty()) {
            Users m = usersService.getById(merchantBlacks.get(0).getMerchantId());
            String shop = m == null || m.getShopName() == null || m.getShopName().isEmpty() ? "该店铺" : m.getShopName();
            return Result.fail("您已被商家【" + shop + "】拉黑，无法购买该店铺商品");
        }

        // 4. 积分抵扣校验：100的倍数、不超过持有积分、不超过订单总额
        int usePoints = dto.getUsePoints() == null ? 0 : dto.getUsePoints();
        if (usePoints < 0 || usePoints % 100 != 0) {
            return Result.fail("抵扣积分须为100的倍数");
        }
        int buyerPoints = buyer.getPoints() == null ? 0 : buyer.getPoints();
        if (usePoints > buyerPoints) {
            return Result.fail("积分不足");
        }
        BigDecimal discount = BigDecimal.valueOf(usePoints).divide(BigDecimal.valueOf(100));
        if (discount.compareTo(total) > 0) {
            return Result.fail("抵扣金额超过订单总额");
        }
        BigDecimal realPay = total.subtract(discount);

        // 5. 钱包余额校验
        BigDecimal balance = buyer.getWalletBalance() == null ? BigDecimal.ZERO : buyer.getWalletBalance();
        if (balance.compareTo(realPay) < 0) {
            return Result.fail("钱包余额不足");
        }

        LocalDateTime now = LocalDateTime.now();
        long ts = System.currentTimeMillis();
        int idx = 0;
        BigDecimal remainingDiscount = discount;
        List<Long> orderIds = new ArrayList<>();

        // 6. 逐商品生成订单：扣库存、加销量，并为每笔订单创建托管资金记录
        for (OrderItem item : items) {
            Orders order = new Orders();
            order.setOrderNo(ts + String.format("%03d", idx++));
            order.setBuyerId(dto.getBuyerId());
            order.setMerchantId(item.product().getMerchantId());
            order.setProductId(item.product().getId());
            order.setProductNum(item.cart().getNum());
            BigDecimal itemTotal = item.product().getDiscountPrice().multiply(BigDecimal.valueOf(item.cart().getNum()));
            order.setTotalAmount(itemTotal);
            BigDecimal itemDiscount = remainingDiscount.min(itemTotal);
            remainingDiscount = remainingDiscount.subtract(itemDiscount);
            order.setUsePoints(itemDiscount.multiply(BigDecimal.valueOf(100)).intValue());
            order.setRealPay(itemTotal.subtract(itemDiscount));
            order.setStatus(1);
            order.setIsAutoConfirm(0);
            order.setCreateTime(now);
            order.setUpdateTime(now);
            save(order);
            orderIds.add(order.getId());

            int newStock = item.product().getStock() - item.cart().getNum();
            item.product().setStock(newStock);
            item.product().setSales((item.product().getSales() == null ? 0 : item.product().getSales()) + item.cart().getNum());
            if (newStock == 0) {
                item.product().setStatus(2);
            }
            productsService.updateById(item.product());

            Escrow escrow = new Escrow();
            escrow.setOrderId(order.getId());
            // 结算金额按订单总价：商家收到总价（现金部分 + 平台补贴积分抵扣部分）
            escrow.setAmount(order.getTotalAmount());
            escrow.setStatus(0);
            escrow.setCreateTime(now);
            escrowService.save(escrow);
        }

        // 7. 扣买家钱包余额与积分，写钱包消费流水
        buyer.setWalletBalance(balance.subtract(realPay));
        buyer.setPoints(buyerPoints - usePoints);
        buyer.setUpdateTime(now);
        usersService.updateById(buyer);

        Wallets wallet = new Wallets();
        wallet.setUserId(dto.getBuyerId());
        wallet.setType(2);
        wallet.setChangeAmount(realPay.negate());
        wallet.setRemark("购买商品消费" + (usePoints > 0 ? "（积分抵扣" + usePoints + "分）" : ""));
        wallet.setCreateTime(now);
        walletsService.save(wallet);

        // 8. 清空已结算的购物车项
        cartService.removeByIds(carts.stream().map(Cart::getId).toList());

        return Result.ok(Map.of(
                "orderIds", orderIds,
                "totalAmount", total,
                "realPay", realPay,
                "usePoints", usePoints));
    }

    /** 确认收货结算（手动或超时自动）：托管资金按商家等级费率扣手续费后打入商家钱包，买家按实付金额获得积分 */
    @Override
    @Transactional
    public Result confirm(Long orderId, boolean auto) {
        // 1. 校验订单处于待收货状态
        Orders order = getById(orderId);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (order.getStatus() == null || order.getStatus() != 1) {
            return Result.fail("订单状态不允许确认收货");
        }
        Users buyer = usersService.getById(order.getBuyerId());
        Users merchant = usersService.getById(order.getMerchantId());
        if (merchant == null) {
            return Result.fail("商家不存在");
        }

        LocalDateTime now = LocalDateTime.now();

        // 2. 查询该订单的托管资金记录
        LambdaQueryWrapper<Escrow> ew = new LambdaQueryWrapper<>();
        ew.eq(Escrow::getOrderId, orderId).eq(Escrow::getStatus, 0);
        Escrow escrow = escrowService.getOne(ew);

        BigDecimal fee = BigDecimal.ZERO;
        BigDecimal merchantIncome = order.getTotalAmount();
        // 3. 结算托管资金：按商家等级费率扣手续费，标记已结算
        if (escrow != null) {
            BigDecimal rate = merchant.getMerchantRate() == null ? BigDecimal.ZERO : merchant.getMerchantRate();
            // 手续费按订单总价计算；商家收入 = 总价 - 手续费（差额即平台补贴）
            fee = order.getTotalAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
            merchantIncome = order.getTotalAmount().subtract(fee);
            escrow.setFee(fee);
            escrow.setStatus(1);
            escrow.setSettleTime(now);
            escrowService.updateById(escrow);
        }

        // 4. 货款打入商家钱包并写收入流水
        BigDecimal merchantBalance = merchant.getWalletBalance() == null ? BigDecimal.ZERO : merchant.getWalletBalance();
        merchant.setWalletBalance(merchantBalance.add(merchantIncome));
        merchant.setUpdateTime(now);
        usersService.updateById(merchant);

        Wallets merchantWallet = new Wallets();
        merchantWallet.setUserId(merchant.getId());
        merchantWallet.setType(4);
        merchantWallet.setChangeAmount(merchantIncome);
        BigDecimal subsidy = order.getTotalAmount().subtract(order.getRealPay());
        merchantWallet.setRemark("订单" + order.getOrderNo() + "货款收入（平台手续费" + fee
                + (subsidy.compareTo(BigDecimal.ZERO) > 0 ? "，含平台补贴" + subsidy : "") + "）");
        merchantWallet.setCreateTime(now);
        walletsService.save(merchantWallet);

        // 5. 买家按实付金额1:1获得积分
        if (buyer != null) {
            int earned = order.getRealPay().setScale(0, RoundingMode.DOWN).intValue();
            buyer.setPoints((buyer.getPoints() == null ? 0 : buyer.getPoints()) + earned);
            buyer.setUpdateTime(now);
            usersService.updateById(buyer);
        }

        // 6. 订单置为已完成，记录确认时间与是否自动确认
        order.setStatus(2);
        order.setConfirmTime(now);
        order.setIsAutoConfirm(auto ? 1 : 0);
        order.setUpdateTime(now);
        updateById(order);
        return Result.ok("确认收货成功");
    }

    /** 订单列表联查商品信息（商品名/图片/店铺名），按买家或商家维度查询 */
    @Override
    public List<OrderVO> listWithProduct(Long buyerId, Long merchantId) {
        return baseMapper.listWithProduct(buyerId, merchantId);
    }
}
