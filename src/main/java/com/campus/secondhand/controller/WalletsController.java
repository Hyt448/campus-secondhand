package com.campus.secondhand.controller;

import com.campus.secondhand.entity.Wallets;
import com.campus.secondhand.service.WalletsService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@RestController
@RequestMapping("/api/wallets")
public class WalletsController {

    private final WalletsService walletsService;

    public WalletsController(WalletsService walletsService) {
        this.walletsService = walletsService;
    }

    @GetMapping("/list")
    public List<Wallets> list() {
        return walletsService.list();
    }

    @GetMapping("/{id}")
    public Wallets getById(@PathVariable Long id) {
        return walletsService.getById(id);
    }

    @PostMapping("/add")
    public boolean add(@RequestBody Wallets wallets) {
        return walletsService.save(wallets);
    }

    @PutMapping("/update")
    public boolean update(@RequestBody Wallets wallets) {
        return walletsService.updateById(wallets);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return walletsService.removeById(id);
    }

    /**
     * 用户钱包流水（1充值 2消费 3退款 4货款收入）
     */
    @GetMapping("/listByUserId")
    public List<Wallets> listByUserId(@RequestParam Long userId,
                                      @RequestParam(required = false) Integer type) {
        LambdaQueryWrapper<Wallets> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Wallets::getUserId, userId);
        if (type != null) {
            wrapper.eq(Wallets::getType, type);
        }
        wrapper.orderByDesc(Wallets::getCreateTime);
        return walletsService.list(wrapper);
    }
}
