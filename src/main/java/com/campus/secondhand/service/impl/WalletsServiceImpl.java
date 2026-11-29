package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.entity.Wallets;
import com.campus.secondhand.mapper.WalletsMapper;
import com.campus.secondhand.service.WalletsService;
import org.springframework.stereotype.Service;

@Service
public class WalletsServiceImpl extends ServiceImpl<WalletsMapper, Wallets> implements WalletsService {
}
