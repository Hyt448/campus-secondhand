package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("complaint")
public class Complaint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long buyerId;
    private Long merchantId;
    private String content;
    private String evidenceImg;
    private Integer status;
    private LocalDateTime auditTime;
    private String rejectReason;
    private Integer confirmStatus;
    private LocalDateTime confirmTime;
    private LocalDateTime expireTime;
    private Integer expired;
    private Integer acknowledged;
    private Integer reportStatus;
    private LocalDateTime createTime;
}
