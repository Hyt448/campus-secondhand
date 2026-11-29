package com.campus.secondhand.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.ReturnApply;

public interface ReturnApplyService extends IService<ReturnApply> {

    Result apply(Long orderId, String reason);

    Result audit(Long id, Integer pass);
}
