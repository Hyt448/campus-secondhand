package com.campus.secondhand.controller;

import com.campus.secondhand.dto.LoginDTO;
import com.campus.secondhand.dto.RegisterDTO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.service.UsersService;
import com.campus.secondhand.util.BcryptUtil;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@RestController
@RequestMapping("/api/users")
public class UsersController {
    private final UsersService usersService;

    public UsersController(UsersService usersService) {
        this.usersService = usersService;
    }

    @GetMapping("/list")
    public List<Users> list(@RequestParam(required = false) Integer role,
                            @RequestParam(required = false) Integer auditStatus,
                            @RequestParam(required = false) Long id) {
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        if (role != null) {
            wrapper.eq(Users::getRole, role);
        }
        if (auditStatus != null) {
            wrapper.eq(Users::getAuditStatus, auditStatus);
        }
        if (id != null) {
            wrapper.eq(Users::getId, id);
        }
        wrapper.orderByDesc(Users::getCreateTime);
        List<Users> list = usersService.list(wrapper);
        list.forEach(u -> u.setPassword(null));
        return list;
    }

    @PostMapping("/register")
    public Result register(@RequestBody RegisterDTO dto) {
        return usersService.register(dto);
    }

    @PostMapping("/login")
    public Result login(@RequestBody LoginDTO loginDTO) {
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Users::getUsername, loginDTO.getUsername());
        Users user = usersService.getOne(wrapper);
        if (user == null) {
            return Result.fail("账号不存在");
        }
        if (!BcryptUtil.match(loginDTO.getPassword(), user.getPassword())) {
            return Result.fail("密码错误");
        }
        if (user.getAuditStatus() == null || user.getAuditStatus() != 1) {
            return Result.fail("账号未通过管理员审核");
        }
        user.setPassword(null);
        return Result.ok(user);
    }

    @PutMapping("/audit/{id}")
    public Result audit(@PathVariable Long id, @RequestParam Integer pass) {
        Users user = usersService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        if (user.getAuditStatus() != null && user.getAuditStatus() == 1) {
            return Result.fail("该用户已审核通过");
        }
        user.setAuditStatus(pass != null && pass == 1 ? 1 : 2);
        usersService.updateById(user);
        return Result.ok(pass == 1 ? "审核通过" : "已拒绝该注册");
    }

    @PutMapping("/update")
    public Result update(@RequestBody Users users) {
        if (users.getId() == null) {
            return Result.fail("缺少用户id");
        }
        users.setPassword(null);
        usersService.updateById(users);
        return Result.ok("修改成功");
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        Users user = usersService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        if (user.getRole() != null && user.getRole() == 2) {
            return Result.fail("不能删除管理员");
        }
        usersService.removeById(id);
        return Result.ok("删除成功");
    }

    @PostMapping("/recharge")
    public Result recharge(@RequestBody Map<String, Object> body) {
        Long userId = toLong(body.get("userId"));
        BigDecimal amount = body.get("amount") == null ? null : new BigDecimal(String.valueOf(body.get("amount")));
        return usersService.recharge(userId, amount);
    }

    @PutMapping("/level")
    public Result setLevel(@RequestBody Map<String, Object> body) {
        Long merchantId = toLong(body.get("merchantId"));
        Integer level = body.get("level") == null ? null : Integer.valueOf(String.valueOf(body.get("level")));
        return usersService.setLevel(merchantId, level);
    }

    @PostMapping("/adjustLevels")
    public Result adjustLevels() {
        return usersService.adjustLevels();
    }

    @PutMapping("/shop/close/{merchantId}")
    public Result closeShop(@PathVariable Long merchantId) {
        return usersService.closeShop(merchantId);
    }

    @PutMapping("/shop/open/{merchantId}")
    public Result openShop(@PathVariable Long merchantId) {
        return usersService.openShop(merchantId);
    }

    // 惩罚：限时封禁发布
    @PostMapping("/punish/ban")
    public Result banPublish(@RequestBody Map<String, Object> body) {
        return usersService.banPublish(toLong(body.get("merchantId")), toInt(body.get("days")));
    }

    // 惩罚：强制关店下架
    @PostMapping("/punish/forceClose")
    public Result forceClose(@RequestBody Map<String, Object> body) {
        return usersService.forceClose(toLong(body.get("merchantId")), toInt(body.get("days")));
    }

    private static Integer toInt(Object v) {
        return v == null ? null : Integer.valueOf(String.valueOf(v));
    }

    private static Long toLong(Object v) {
        return v == null ? null : Long.valueOf(String.valueOf(v));
    }
}
