package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.entity.Blacklist;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface BlacklistMapper extends BaseMapper<Blacklist> {

    // 近30天各买家订单数
    @Select("SELECT buyer_id AS buyerId, COUNT(*) AS cnt FROM orders " +
            "WHERE create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) GROUP BY buyer_id")
    List<Map<String, Object>> orderCount30Group();

    // 近30天各买家退货订单数（status=4 已退货退款）
    @Select("SELECT buyer_id AS buyerId, COUNT(*) AS cnt FROM orders " +
            "WHERE status = 4 AND create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) GROUP BY buyer_id")
    List<Map<String, Object>> returnCount30Group();

    // 近30天各买家被驳回投诉数（status=2 驳回）
    @Select("SELECT buyer_id AS buyerId, COUNT(*) AS cnt FROM complaint " +
            "WHERE status = 2 AND create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) GROUP BY buyer_id")
    List<Map<String, Object>> rejectedComplaint30Group();

    // 某商家的买家列表（按购买订单数排序）
    @Select("SELECT o.buyer_id AS id, u.name, u.username, COUNT(o.id) AS orderCount " +
            "FROM orders o JOIN users u ON o.buyer_id = u.id " +
            "WHERE o.merchant_id = #{merchantId} " +
            "GROUP BY o.buyer_id, u.name, u.username ORDER BY orderCount DESC, id ASC")
    List<Map<String, Object>> merchantBuyers(@Param("merchantId") Long merchantId);
}
