package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.entity.Complaint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ComplaintMapper extends BaseMapper<Complaint> {

    // 全部投诉（联查买家姓名、商家姓名/店铺名、订单信息）
    @Select("SELECT c.id, c.order_id, c.buyer_id, c.merchant_id, c.content, c.status, " +
            "c.evidence_img, c.reject_reason, c.confirm_status, " +
            "DATE_FORMAT(c.create_time, '%Y-%m-%dT%H:%i:%s') AS create_time, " +
            "DATE_FORMAT(c.audit_time, '%Y-%m-%dT%H:%i:%s') AS audit_time, " +
            "DATE_FORMAT(c.confirm_time, '%Y-%m-%dT%H:%i:%s') AS confirm_time, " +
            "u1.name AS buyer_name, u2.name AS merchant_name, u2.shop_name, " +
            "o.order_no, p.product_name " +
            "FROM complaint c " +
            "LEFT JOIN users u1 ON c.buyer_id = u1.id " +
            "LEFT JOIN users u2 ON c.merchant_id = u2.id " +
            "LEFT JOIN orders o ON c.order_id = o.id " +
            "LEFT JOIN products p ON o.product_id = p.id " +
            "ORDER BY c.status ASC, c.create_time DESC, c.id DESC")
    List<Map<String, Object>> listAll();

    // 某商家近 N 天已审核通过的投诉列表（联查买家姓名）
    @Select("SELECT c.id, c.order_id, c.content, c.evidence_img, " +
            "DATE_FORMAT(c.create_time, '%Y-%m-%dT%H:%i:%s') AS create_time, " +
            "u.name AS buyer_name " +
            "FROM complaint c LEFT JOIN users u ON c.buyer_id = u.id " +
            "WHERE c.merchant_id = #{merchantId} AND c.status = 1 " +
            "AND (c.confirm_status = 1 OR (c.confirm_status IS NULL AND c.expired = 1)) " +
            "AND (c.report_status IS NULL OR c.report_status != 1) " +
            "AND c.create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "ORDER BY c.create_time DESC, c.id DESC")
    List<Map<String, Object>> listByMerchant(@Param("merchantId") Long merchantId, @Param("days") int days);
}
