package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.entity.Banner;
import com.campus.secondhand.mapper.BannerMapper;
import com.campus.secondhand.service.BannerService;
import org.springframework.stereotype.Service;

@Service
public class BannerServiceImpl extends ServiceImpl<BannerMapper, Banner> implements BannerService {
}
