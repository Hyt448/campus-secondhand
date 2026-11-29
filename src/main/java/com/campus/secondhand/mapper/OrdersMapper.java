package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.dto.OrderVO;
import com.campus.secondhand.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    List<OrderVO> listWithProduct(@Param("buyerId") Long buyerId, @Param("merchantId") Long merchantId);
}
