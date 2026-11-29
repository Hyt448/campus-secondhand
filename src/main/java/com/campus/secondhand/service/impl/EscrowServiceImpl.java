package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.entity.Escrow;
import com.campus.secondhand.mapper.EscrowMapper;
import com.campus.secondhand.service.EscrowService;
import org.springframework.stereotype.Service;

@Service
public class EscrowServiceImpl extends ServiceImpl<EscrowMapper, Escrow> implements EscrowService {
}