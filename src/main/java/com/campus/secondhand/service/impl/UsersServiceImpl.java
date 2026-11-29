package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.dto.RegisterDTO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.entity.Products;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.entity.Wallets;
import com.campus.secondhand.mapper.CommentMapper;
import com.campus.secondhand.mapper.OrdersMapper;
import com.campus.secondhand.mapper.UsersMapper;
import com.campus.secondhand.service.ProductsService;
import com.campus.secondhand.service.UsersService;
import com.campus.secondhand.service.WalletsService;
import com.campus.secondhand.util.BcryptUtil;
import com.campus.secondhand.util.CaptchaUtil;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class UsersServiceImpl extends ServiceImpl<UsersMapper, Users> implements UsersService {

    public static final Map<Integer, BigDecimal> LEVEL_RATE = Map.of(
            1, new BigDecimal("0.001"),
            2, new BigDecimal("0.002"),
            3, new BigDecimal("0.005"),
            4, new BigDecimal("0.0075"),
            5, new BigDecimal("0.01"));

    private final WalletsService walletsService;
    private final ProductsService productsService;
    private final CommentMapper commentMapper;
    private final OrdersMapper ordersMapper;

    public UsersServiceImpl(WalletsService walletsService, ProductsService productsService, CommentMapper commentMapper,
                            OrdersMapper ordersMapper) {
        this.walletsService = walletsService;
        this.productsService = productsService;
        this.commentMapper = commentMapper;
        this.ordersMapper = ordersMapper;
    }

    @Override
    public Result register(RegisterDTO dto) {
        if (!CaptchaUtil.verify(dto.getCaptchaId(), dto.getCaptchaCode())) {
            return Result.fail("验证码错误或已过期");
        }
        if (dto.getUsername() == null || dto.getUsername().isBlank()) {
            return Result.fail("账号不能为空");
        }
        if (dto.getPassword() == null || dto.getPassword().length() < 6) {
            return Result.fail("密码至少6位");
        }
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Users::getUsername, dto.getUsername());
        if (count(wrapper) > 0) {
            return Result.fail("账号已存在");
        }
        if (dto.getName() == null || dto.getName().isBlank()) {
            return Result.fail("姓名不能为空");
        }
        if (dto.getPhone() == null || !dto.getPhone().matches("\\d{11}")) {
            return Result.fail("手机号须为11位数字");
        }
        if (dto.getBankAccount() == null || !dto.getBankAccount().matches("\\d{16}")) {
            return Result.fail("银行账号须为16位数字");
        }
        Integer role = dto.getRole() == null ? 1 : dto.getRole();
        if (role != 1 && role != 3) {
            return Result.fail("角色不合法（1=普通用户 3=商家）");
        }
        Users user = new Users();
        user.setUsername(dto.getUsername());
        user.setPassword(BcryptUtil.encode(dto.getPassword()));
        user.setName(dto.getName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setCity(dto.getCity());
        user.setGender(dto.getGender());
        user.setBankAccount(dto.getBankAccount());
        user.setRole(role);
        user.setAuditStatus(0);
        user.setWalletBalance(BigDecimal.ZERO);
        user.setPoints(0);
        if (role == 3) {
            if (dto.getShopName() == null || dto.getShopName().isBlank()) {
                return Result.fail("店铺名称不能为空");
            }
            if (dto.getLicenseImg() == null || dto.getLicenseImg().isBlank()
                    || dto.getIdCardImg() == null || dto.getIdCardImg().isBlank()) {
                return Result.fail("商家注册须上传营业执照和身份证图片");
            }
            user.setShopName(dto.getShopName());
            user.setIdCardImg(dto.getIdCardImg());
            user.setLicenseImg(dto.getLicenseImg());
            user.setMerchantLevel(5);
            user.setMerchantRate(new BigDecimal("0.01"));
            user.setShopStatus(1);
        }
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        save(user);
        return Result.ok("注册成功，等待管理员审核");
    }

    @Override
    public Result recharge(Long userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.fail("充值金额必须大于0");
        }
        Users user = getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        BigDecimal balance = user.getWalletBalance() == null ? BigDecimal.ZERO : user.getWalletBalance();
        user.setWalletBalance(balance.add(amount));
        user.setUpdateTime(LocalDateTime.now());
        updateById(user);

        Wallets wallet = new Wallets();
        wallet.setUserId(userId);
        wallet.setType(1);
        wallet.setChangeAmount(amount);
        wallet.setRemark("管理员充值");
        wallet.setCreateTime(LocalDateTime.now());
        walletsService.save(wallet);
        return Result.ok("充值成功，余额 " + user.getWalletBalance());
    }

    @Override
    public Result setLevel(Long merchantId, Integer level) {
        if (level == null || level < 1 || level > 5) {
            return Result.fail("等级须为1-5");
        }
        Users merchant = getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        merchant.setMerchantLevel(level);
        merchant.setMerchantRate(LEVEL_RATE.get(level));
        merchant.setUpdateTime(LocalDateTime.now());
        updateById(merchant);
        return Result.ok("商家等级已设置为 " + level + " 级，费率 " + merchant.getMerchantRate());
    }

    @Override
    public Result adjustLevels() {
        LocalDateTime monthAgo = LocalDateTime.now().minusMonths(1);
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Users::getRole, 3).eq(Users::getAuditStatus, 1);
        List<Users> merchants = list(wrapper);
        int changed = 0;
        for (Users merchant : merchants) {
            // 注册未满1个月不调整
            if (merchant.getCreateTime() != null && merchant.getCreateTime().isAfter(monthAgo)) {
                continue;
            }
            // 近30天评价数<5不调整
            long commentCount = commentMapper.countMerchantScore30(merchant.getId(), 30);
            if (commentCount < 5) {
                continue;
            }
            Double avg = commentMapper.avgMerchantScore30(merchant.getId(), 30);
            if (avg == null) {
                continue;
            }
            long orderCount = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                    .eq(Orders::getMerchantId, merchant.getId())
                    .ge(Orders::getCreateTime, cutoff));
            long returnCount = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                    .eq(Orders::getMerchantId, merchant.getId())
                    .eq(Orders::getStatus, 4)
                    .ge(Orders::getCreateTime, cutoff));
            double rating = avg / 5.0 * 100;
            double returnRate = orderCount == 0 ? 0 : returnCount * 100.0 / orderCount;
            int level = merchant.getMerchantLevel() == null ? 5 : merchant.getMerchantLevel();
            int newLevel = level;
            // 5最低 1最高：升级=数字减1，降级=数字加1
            if (rating >= 80 && orderCount >= 20 && returnRate <= 20) {
                newLevel = Math.max(1, level - 1);
            } else if (rating < 70 || returnRate > 40) {
                newLevel = Math.min(5, level + 1);
            }
            if (newLevel != level) {
                merchant.setMerchantLevel(newLevel);
                merchant.setMerchantRate(LEVEL_RATE.get(newLevel));
                merchant.setUpdateTime(LocalDateTime.now());
                updateById(merchant);
                changed++;
            }
        }
        return Result.ok("已调整 " + changed + " 个商家等级");
    }

    @Override
    public Result closeShop(Long merchantId) {
        Users merchant = getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        merchant.setShopStatus(0);
        merchant.setUpdateTime(LocalDateTime.now());
        updateById(merchant);
        offShelfAllProducts(merchantId);
        return Result.ok("店铺已关闭，在售商品已全部下架");
    }

    @Override
    public Result openShop(Long merchantId) {
        Users merchant = getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (merchant.getForceCloseUntil() != null && merchant.getForceCloseUntil().isAfter(now)) {
            return Result.fail("店铺因违规被强制关闭，距离开业还有 " + remainText(merchant.getForceCloseUntil()));
        }
        clearForceCloseUntil(merchantId);
        merchant.setForceCloseUntil(null);
        merchant.setShopStatus(1);
        merchant.setUpdateTime(now);
        updateById(merchant);
        long reListed = reopenProducts(merchantId);
        return Result.ok("店铺已重新开启，自动上架 " + reListed + " 件商品");
    }

    @Override
    public Result banPublish(Long merchantId, Integer days) {
        if (days == null || days < 1 || days > 365) {
            return Result.fail("天数须为1-365");
        }
        Users merchant = getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        merchant.setBanPublishUntil(LocalDateTime.now().plusDays(days));
        merchant.setUpdateTime(LocalDateTime.now());
        updateById(merchant);
        return Result.ok("已禁止该商家发布商品 " + days + " 天");
    }

    @Override
    public Result forceClose(Long merchantId, Integer days) {
        if (days == null || days < 1 || days > 365) {
            return Result.fail("天数须为1-365");
        }
        Users merchant = getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        merchant.setForceCloseUntil(LocalDateTime.now().plusDays(days));
        merchant.setShopStatus(0);
        merchant.setUpdateTime(LocalDateTime.now());
        updateById(merchant);
        offShelfAllProducts(merchantId);
        return Result.ok("已强制关闭店铺 " + days + " 天，全部在售商品已下架");
    }

    @Override
    public void autoRecoverExpiredForceClose() {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Users::getRole, 3)
                .eq(Users::getShopStatus, 0)
                .isNotNull(Users::getForceCloseUntil)
                .le(Users::getForceCloseUntil, now);
        List<Users> merchants = list(wrapper);
        int count = 0;
        for (Users merchant : merchants) {
            clearForceCloseUntil(merchant.getId());
            merchant.setForceCloseUntil(null);
            merchant.setShopStatus(1);
            merchant.setUpdateTime(now);
            updateById(merchant);
            reopenProducts(merchant.getId());
            count++;
        }
        if (count > 0) {
            System.out.println("已自动恢复 " + count + " 家强制关店到期店铺");
        }
    }

    // 在售商品全部下架并打歇业标记
    private void offShelfAllProducts(Long merchantId) {
        LambdaQueryWrapper<Products> pw = new LambdaQueryWrapper<>();
        pw.eq(Products::getMerchantId, merchantId).eq(Products::getStatus, 1);
        Products update = new Products();
        update.setStatus(0);
        update.setOffByShop(1);
        update.setUpdateTime(LocalDateTime.now());
        productsService.update(update, pw);
    }

    // 重新上架歇业/封店时被打标下架的商品（审核通过且仍有库存），手动下架的不动；返回上架数量
    private long reopenProducts(Long merchantId) {
        LambdaQueryWrapper<Products> pw = new LambdaQueryWrapper<>();
        pw.eq(Products::getMerchantId, merchantId)
                .eq(Products::getOffByShop, 1)
                .eq(Products::getAuditStatus, 1)
                .eq(Products::getStatus, 0)
                .gt(Products::getStock, 0);
        long reListed = productsService.count(pw);
        if (reListed > 0) {
            Products update = new Products();
            update.setStatus(1);
            update.setOffByShop(0);
            update.setUpdateTime(LocalDateTime.now());
            productsService.update(update, pw);
        }
        // 清理剩余标记（审核未通过/无库存的），避免残留影响下次开关店
        LambdaQueryWrapper<Products> clear = new LambdaQueryWrapper<>();
        clear.eq(Products::getMerchantId, merchantId).eq(Products::getOffByShop, 1);
        Products clearUpdate = new Products();
        clearUpdate.setOffByShop(0);
        clearUpdate.setUpdateTime(LocalDateTime.now());
        productsService.update(clearUpdate, clear);
        return reListed;
    }

    private String remainText(LocalDateTime until) {
        Duration d = Duration.between(LocalDateTime.now(), until);
        long days = d.toDays();
        long hours = d.toHours() % 24;
        return days + " 天 " + hours + " 小时";
    }

    // updateById 默认忽略 null 字段，清空惩罚截止时间须用显式 set
    private void clearForceCloseUntil(Long merchantId) {
        update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Users>()
                .eq(Users::getId, merchantId)
                .set(Users::getForceCloseUntil, null));
    }
}
