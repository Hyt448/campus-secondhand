package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("complaint_report")
public class ComplaintReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long complaintId;
    private Long merchantId;
    private String content;
    private String img;
    private Integer status;
    private String rejectReason;
    private LocalDateTime createTime;
    private LocalDateTime auditTime;
}
