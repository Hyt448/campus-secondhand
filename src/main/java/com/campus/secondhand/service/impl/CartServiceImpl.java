package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.entity.Cart;
import com.campus.secondhand.mapper.CartMapper;
import com.campus.secondhand.service.CartService;
import org.springframework.stereotype.Service;

@Service
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {
}