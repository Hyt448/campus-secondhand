package com.campus.secondhand.controller;

import com.campus.secondhand.entity.Banner;
import com.campus.secondhand.service.BannerService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@RestController
@RequestMapping("/api/banner")
public class BannerController {

    private final BannerService bannerService;

    public BannerController(BannerService bannerService) {
        this.bannerService = bannerService;
    }

    // 首页轮播图：status=1 只返回启用的
    @GetMapping("/list")
    public List<Banner> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Banner::getStatus, status);
        }
        wrapper.orderByAsc(Banner::getSort);
        return bannerService.list(wrapper);
    }

    @GetMapping("/{id}")
    public Banner getById(@PathVariable Long id) {
        return bannerService.getById(id);
    }

    @PostMapping("/add")
    public boolean add(@RequestBody Banner banner) {
        return bannerService.save(banner);
    }

    @PutMapping("/update")
    public boolean update(@RequestBody Banner banner) {
        return bannerService.updateById(banner);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return bannerService.removeById(id);
    }
}
