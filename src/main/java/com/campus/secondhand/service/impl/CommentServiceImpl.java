package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Comment;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.mapper.CommentMapper;
import com.campus.secondhand.service.CommentService;
import com.campus.secondhand.service.OrdersService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final OrdersService ordersService;

    public CommentServiceImpl(OrdersService ordersService) {
        this.ordersService = ordersService;
    }

    @Override
    public Result commentProduct(Long orderId, Integer score, String content) {
        Orders order = checkOrder(orderId);
        if (order == null) {
            return Result.fail("订单不存在或未完成，不能评价");
        }
        if (score == null || score < 1 || score > 5) {
            return Result.fail("评分须为1-5星");
        }
        Comment comment = findOrCreate(order);
        if (comment.getProductScore() != null) {
            return Result.fail("该订单已评价过商品");
        }
        comment.setProductScore(score);
        comment.setProductContent(content);
        saveComment(comment);
        return Result.ok("商品评价成功");
    }

    @Override
    public Result commentMerchant(Long orderId, Integer score, String content) {
        Orders order = checkOrder(orderId);
        if (order == null) {
            return Result.fail("订单不存在或未完成，不能评价");
        }
        if (score == null || score < 1 || score > 5) {
            return Result.fail("评分须为1-5星");
        }
        Comment comment = findOrCreate(order);
        if (comment.getMerchantScore() != null) {
            return Result.fail("该订单已评价过商家");
        }
        comment.setMerchantScore(score);
        comment.setMerchantContent(content);
        saveComment(comment);
        return Result.ok("商家服务评价成功");
    }

    @Override
    public Result commentBuyer(Long orderId, Integer score, String content) {
        Orders order = ordersService.getById(orderId);
        if (order == null) {
            return Result.fail("订单不存在");
        }
        // 商家可对购买/退货订单的买家进行评价
        if (order.getStatus() == null || (order.getStatus() != 2 && order.getStatus() != 4)) {
            return Result.fail("订单未完成，不能评价买家");
        }
        if (score == null || score < 1 || score > 5) {
            return Result.fail("评分须为1-5星");
        }
        Comment comment = findOrCreate(order);
        if (comment.getBuyerScore() != null) {
            return Result.fail("该订单已评价过买家");
        }
        comment.setBuyerScore(score);
        comment.setBuyerContent(content);
        saveComment(comment);
        return Result.ok("买家评价成功");
    }
    
    //校验订单是否符合评价条件
    private Orders checkOrder(Long orderId) {
        if (orderId == null) {
            return null;
        }
        Orders order = ordersService.getById(orderId);
        if (order == null || order.getStatus() == null || order.getStatus() != 2) {
            return null;
        }
        return order;
    }

    //找这条订单对应的评价记录，找不到就新建一条空的评价对象。
    private Comment findOrCreate(Orders order) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getOrderId, order.getId());
        Comment comment = getOne(wrapper);
        if (comment == null) {
            comment = new Comment();
            comment.setOrderId(order.getId());
            comment.setProductId(order.getProductId());
            comment.setBuyerId(order.getBuyerId());
            comment.setMerchantId(order.getMerchantId());
            comment.setCreateTime(LocalDateTime.now());
        }
        return comment;
    }

    //保存或者更新评价记录
    private void saveComment(Comment comment) {
        if (comment.getId() == null) {
            save(comment);
        } else {
            updateById(comment);
        }
    }
}
