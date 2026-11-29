package com.campus.secondhand.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.secondhand.dto.RegisterDTO;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Users;

import java.math.BigDecimal;

public interface UsersService extends IService<Users> {

    Result register(RegisterDTO dto);

    Result recharge(Long userId, BigDecimal amount);

    Result setLevel(Long merchantId, Integer level);

    Result adjustLevels();

    Result closeShop(Long merchantId);

    Result openShop(Long merchantId);

    Result banPublish(Long merchantId, Integer days);

    Result forceClose(Long merchantId, Integer days);

    void autoRecoverExpiredForceClose();
}
