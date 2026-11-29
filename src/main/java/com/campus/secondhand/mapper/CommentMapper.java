package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    @Select("SELECT AVG(merchant_score) FROM comment WHERE merchant_id = #{merchantId} AND merchant_score IS NOT NULL")
    Double avgMerchantScore(@Param("merchantId") Long merchantId);

    // 近N天商家服务评分平均分
    @Select("SELECT AVG(merchant_score) FROM comment WHERE merchant_id = #{merchantId} AND merchant_score IS NOT NULL " +
            "AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    Double avgMerchantScore30(@Param("merchantId") Long merchantId, @Param("days") int days);

    // 近N天商家服务评分评价数
    @Select("SELECT COUNT(*) FROM comment WHERE merchant_id = #{merchantId} AND merchant_score IS NOT NULL " +
            "AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    long countMerchantScore30(@Param("merchantId") Long merchantId, @Param("days") int days);

    // 近N天差评数（商品分或服务分<=2）
    @Select("SELECT COUNT(*) FROM comment WHERE merchant_id = #{merchantId} " +
            "AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "AND (merchant_score <= 2 OR product_score <= 2)")
    long countBadReviews30(@Param("merchantId") Long merchantId, @Param("days") int days);

    @Select("SELECT AVG(buyer_score) FROM comment WHERE buyer_id = #{buyerId} AND buyer_score IS NOT NULL")
    Double avgBuyerScore(@Param("buyerId") Long buyerId);

    @Select("SELECT AVG(product_score) FROM comment WHERE product_id = #{productId} AND product_score IS NOT NULL")
    Double avgProductScore(@Param("productId") Long productId);

    // 买家对商家的评价明细（商品分/服务分），带商品名
    @Select("SELECT c.id, c.order_id, c.product_id, c.buyer_id, c.merchant_id, c.product_score, c.merchant_score, c.buyer_score, " +
            "c.product_content, c.merchant_content, c.buyer_content, " +
            "DATE_FORMAT(c.create_time, '%Y-%m-%dT%H:%i:%s') AS create_time, p.product_name " +
            "FROM comment c LEFT JOIN products p ON c.product_id = p.id " +
            "WHERE c.merchant_id = #{merchantId} AND (c.product_score IS NOT NULL OR c.merchant_score IS NOT NULL) " +
            "ORDER BY c.create_time DESC, c.id DESC")
    List<Map<String, Object>> listMerchantComments(@Param("merchantId") Long merchantId);

    // 商家对买家的评价明细，带店铺名/商品名
    @Select("SELECT c.id, c.order_id, c.product_id, c.buyer_id, c.merchant_id, c.product_score, c.merchant_score, c.buyer_score, " +
            "c.product_content, c.merchant_content, c.buyer_content, " +
            "DATE_FORMAT(c.create_time, '%Y-%m-%dT%H:%i:%s') AS create_time, " +
            "p.product_name, u.shop_name, u.name AS merchant_name " +
            "FROM comment c LEFT JOIN products p ON c.product_id = p.id LEFT JOIN users u ON c.merchant_id = u.id " +
            "WHERE c.buyer_id = #{buyerId} AND c.buyer_score IS NOT NULL " +
            "ORDER BY c.create_time DESC, c.id DESC")
    List<Map<String, Object>> listBuyerComments(@Param("buyerId") Long buyerId);

    // 某商家所有买家的好评率聚合（买家无评价时 avg 为 null）
    @Select("SELECT u.id AS buyer_id, u.name, u.username, " +
            "ROUND(AVG(c.buyer_score), 1) AS avg_score, " +
            "ROUND(AVG(c.buyer_score) / 5 * 100, 1) AS rating, " +
            "COUNT(c.id) AS comment_count " +
            "FROM users u " +
            "LEFT JOIN comment c ON c.buyer_id = u.id AND c.buyer_score IS NOT NULL " +
            "WHERE u.id IN (SELECT DISTINCT buyer_id FROM orders WHERE merchant_id = #{merchantId}) " +
            "GROUP BY u.id, u.name, u.username " +
            "ORDER BY u.id")
    List<Map<String, Object>> listBuyerRatingsByMerchant(@Param("merchantId") Long merchantId);
}
