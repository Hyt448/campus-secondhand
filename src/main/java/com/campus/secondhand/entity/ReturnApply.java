package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("return_apply")
public class ReturnApply {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String reason;
    private Integer status;
    private LocalDateTime applyTime;
    private LocalDateTime auditTime;
}