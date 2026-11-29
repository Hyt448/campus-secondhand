package com.campus.secondhand.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Comment;

public interface CommentService extends IService<Comment> {

    Result commentProduct(Long orderId, Integer score, String content);

    Result commentMerchant(Long orderId, Integer score, String content);

    Result commentBuyer(Long orderId, Integer score, String content);
}
