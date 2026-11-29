package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long productId;
    private Long buyerId;
    private Long merchantId;
    private Integer productScore;
    private Integer merchantScore;
    private Integer buyerScore;
    private String productContent;
    private String merchantContent;
    private String buyerContent;
    private LocalDateTime createTime;
}