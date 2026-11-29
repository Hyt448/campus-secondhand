package com.campus.secondhand.controller;

import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.Comment;
import com.campus.secondhand.mapper.CommentMapper;
import com.campus.secondhand.service.CommentService;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@RestController
@RequestMapping("/api/comment")
public class CommentController {

    private final CommentService commentService;
    private final CommentMapper commentMapper;

    public CommentController(CommentService commentService, CommentMapper commentMapper) {
        this.commentService = commentService;
        this.commentMapper = commentMapper;
    }

    @GetMapping("/list")
    public List<Comment> list() {
        return commentService.list();
    }

    @GetMapping("/{id}")
    public Comment getById(@PathVariable Long id) {
        return commentService.getById(id);
    }

    @PostMapping("/add")
    public boolean add(@RequestBody Comment comment) {
        return commentService.save(comment);
    }

    @PutMapping("/update")
    public boolean update(@RequestBody Comment comment) {
        return commentService.updateById(comment);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return commentService.removeById(id);
    }

    /**
     * 买家评价商品（订单已完成）
     * body: {"orderId":1,"score":5,"content":"很好"}
     */
    @PostMapping("/product")
    public Result commentProduct(@RequestBody Map<String, Object> body) {
        return commentService.commentProduct(
                toLong(body.get("orderId")),
                body.get("score") == null ? null : Integer.valueOf(String.valueOf(body.get("score"))),
                body.get("content") == null ? null : String.valueOf(body.get("content")));
    }

    /**
     * 买家评价商家服务态度（订单已完成）
     * body: {"orderId":1,"score":5,"content":"服务好"}
     */
    @PostMapping("/merchant")
    public Result commentMerchant(@RequestBody Map<String, Object> body) {
        return commentService.commentMerchant(
                toLong(body.get("orderId")),
                body.get("score") == null ? null : Integer.valueOf(String.valueOf(body.get("score"))),
                body.get("content") == null ? null : String.valueOf(body.get("content")));
    }

    /**
     * 商家评价买家（购买/退货订单）
     * body: {"orderId":1,"score":5,"content":"爽快"}
     */
    @PostMapping("/buyer")
    public Result commentBuyer(@RequestBody Map<String, Object> body) {
        return commentService.commentBuyer(
                toLong(body.get("orderId")),
                body.get("score") == null ? null : Integer.valueOf(String.valueOf(body.get("score"))),
                body.get("content") == null ? null : String.valueOf(body.get("content")));
    }

    /**
     * 商品评价列表
     */
    @GetMapping("/listByProductId")
    public List<Comment> listByProductId(@RequestParam Long productId) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getProductId, productId)
                .isNotNull(Comment::getProductScore)
                .orderByDesc(Comment::getCreateTime);
        return commentService.list(wrapper);
    }

    /**
     * 商家好评率聚合（平均分/百分制好评率/评价数）
     */
    @GetMapping("/merchantRating")
    public Map<String, Object> merchantRating(@RequestParam Long merchantId) {
        Double avg = commentMapper.avgMerchantScore(merchantId);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getMerchantId, merchantId).isNotNull(Comment::getMerchantScore);
        long count = commentService.count(wrapper);
        Map<String, Object> info = new HashMap<>();
        info.put("avgScore", avg == null ? 0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        info.put("rating", avg == null ? 0 : BigDecimal.valueOf(avg / 5.0 * 100).setScale(1, RoundingMode.HALF_UP));
        info.put("commentCount", count);
        return info;
    }

    /**
     * 买家对商家的评价明细（商品评价 + 服务评价），带商品名
     */
    @GetMapping("/listByMerchantId")
    public List<Map<String, Object>> listByMerchantId(@RequestParam Long merchantId) {
        return commentMapper.listMerchantComments(merchantId);
    }

    /**
     * 商家对买家的评价明细，带店铺名/商品名
     */
    @GetMapping("/listByBuyerId")
    public List<Map<String, Object>> listByBuyerId(@RequestParam Long buyerId) {
        return commentMapper.listBuyerComments(buyerId);
    }

    /**
     * 某商家的所有买家好评率聚合（订单/退货/买家评价页展示用）
     */
    @GetMapping("/buyerRatingList")
    public List<Map<String, Object>> buyerRatingList(@RequestParam Long merchantId) {
        return commentMapper.listBuyerRatingsByMerchant(merchantId);
    }

    /**
     * 买家好评率聚合
     */
    @GetMapping("/buyerRating")
    public Map<String, Object> buyerRating(@RequestParam Long buyerId) {
        Double avg = commentMapper.avgBuyerScore(buyerId);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getBuyerId, buyerId).isNotNull(Comment::getBuyerScore);
        long count = commentService.count(wrapper);
        Map<String, Object> info = new HashMap<>();
        info.put("avgScore", avg == null ? 0 : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        info.put("rating", avg == null ? 0 : BigDecimal.valueOf(avg / 5.0 * 100).setScale(1, RoundingMode.HALF_UP));
        info.put("commentCount", count);
        return info;
    }

    private static Long toLong(Object v) {
        return v == null ? null : Long.valueOf(String.valueOf(v));
    }
}
