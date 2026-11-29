package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Blacklist;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.mapper.BlacklistMapper;
import com.campus.secondhand.service.UsersService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/blacklist")
public class BlacklistController {

    private final BlacklistMapper blacklistMapper;
    private final UsersService usersService;

    public BlacklistController(BlacklistMapper blacklistMapper, UsersService usersService) {
        this.blacklistMapper = blacklistMapper;
        this.usersService = usersService;
    }

    // 管理员"买家拉黑"界面：普通用户 + 近30天恶意投诉率/退货率 + 平台拉黑状态
    @GetMapping("/adminList")
    public List<Map<String, Object>> adminList() {
        List<Users> buyers = usersService.list(new LambdaQueryWrapper<Users>()
                .eq(Users::getRole, 1).orderByDesc(Users::getCreateTime));
        Map<Long, Long> orderCnt = groupCnt(blacklistMapper.orderCount30Group());
        Map<Long, Long> returnCnt = groupCnt(blacklistMapper.returnCount30Group());
        Map<Long, Long> rejectedCnt = groupCnt(blacklistMapper.rejectedComplaint30Group());
        Set<Long> blacked = new HashSet<>(blacklistMapper.selectList(new LambdaQueryWrapper<Blacklist>()
                .isNull(Blacklist::getMerchantId)).stream().map(Blacklist::getBuyerId).toList());

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Users u : buyers) {
            long oc = orderCnt.getOrDefault(u.getId(), 0L);
            long rc = returnCnt.getOrDefault(u.getId(), 0L);
            long rj = rejectedCnt.getOrDefault(u.getId(), 0L);
            Map<String, Object> row = new HashMap<>();
            row.put("id", u.getId());
            row.put("username", u.getUsername());
            row.put("name", u.getName());
            row.put("phone", u.getPhone());
            row.put("role", u.getRole());
            row.put("auditStatus", u.getAuditStatus());
            row.put("orderCount", oc);
            row.put("returnCount", rc);
            row.put("rejectedCount", rj);
            row.put("returnRate", rate(rc, oc));
            row.put("maliciousRate", rate(rj, oc));
            row.put("blacklisted", blacked.contains(u.getId()));
            rows.add(row);
        }
        return rows;
    }

    // 商家"黑名单"界面：买过本店商品的买家 + 拉黑状态
    @GetMapping("/merchantBuyers")
    public List<Map<String, Object>> merchantBuyers(@RequestParam Long merchantId) {
        List<Map<String, Object>> rows = blacklistMapper.merchantBuyers(merchantId);
        Set<Long> blacked = new HashSet<>(blacklistMapper.selectList(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getMerchantId, merchantId)).stream().map(Blacklist::getBuyerId).toList());
        rows.forEach(r -> r.put("blacklisted", blacked.contains(toLong(r.get("id")))));
        return rows;
    }

    // 拉黑：merchantId 为空 = 平台拉黑，否则为商家拉黑该买家
    @PostMapping
    public Result add(@RequestBody Map<String, Object> body) {
        Long buyerId = toLong(body.get("buyerId"));
        Long merchantId = toLong(body.get("merchantId"));
        if (buyerId == null) {
            return Result.fail("缺少买家id");
        }
        Users buyer = usersService.getById(buyerId);
        if (buyer == null) {
            return Result.fail("买家不存在");
        }
        if (buyer.getRole() == null || buyer.getRole() != 1) {
            return Result.fail("仅普通用户可被拉黑");
        }
        if (merchantId != null) {
            Users merchant = usersService.getById(merchantId);
            if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
                return Result.fail("商家不存在");
            }
        }
        LambdaQueryWrapper<Blacklist> w = new LambdaQueryWrapper<>();
        w.eq(Blacklist::getBuyerId, buyerId);
        if (merchantId == null) {
            w.isNull(Blacklist::getMerchantId);
        } else {
            w.eq(Blacklist::getMerchantId, merchantId);
        }
        // 查重：已经存在拉黑记录，返回失败提示。
        if (blacklistMapper.selectCount(w) > 0) {
            return Result.fail(merchantId == null ? "该买家已被平台拉黑" : "该买家已被本店拉黑");
        }
        Blacklist b = new Blacklist();
        b.setBuyerId(buyerId);
        b.setMerchantId(merchantId);
        b.setCreateTime(LocalDateTime.now());
        blacklistMapper.insert(b);
        return Result.ok(merchantId == null ? "已平台拉黑该买家" : "已拉黑该买家");
    }

    // 取消拉黑：merchantId 为空 = 取消平台拉黑
    @DeleteMapping
    public Result remove(@RequestParam Long buyerId, @RequestParam(required = false) Long merchantId) {
        LambdaQueryWrapper<Blacklist> w = new LambdaQueryWrapper<>();
        w.eq(Blacklist::getBuyerId, buyerId);
        if (merchantId == null) {
            w.isNull(Blacklist::getMerchantId);
        } else {
            w.eq(Blacklist::getMerchantId, merchantId);
        }
        blacklistMapper.delete(w);
        return Result.ok("已取消拉黑");
    }

    private Map<Long, Long> groupCnt(List<Map<String, Object>> list) {
        Map<Long, Long> map = new HashMap<>();
        for (Map<String, Object> m : list) {
            Long id = toLong(m.get("buyerId"));
            Long cnt = toLong(m.get("cnt"));
            if (id != null) {
                map.put(id, cnt == null ? 0L : cnt);
            }
        }
        return map;
    }

    private double rate(long part, long total) {
        if (total == 0) {
            return 0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }

    private Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
