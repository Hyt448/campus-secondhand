package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("users")
public class Users {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String name;
    private String phone;
    private String email;
    private String city;
    private Integer gender;
    private String bankAccount;
    private Integer role;
    private Integer auditStatus;
    private BigDecimal walletBalance;
    private Integer points;
    private Integer merchantLevel;
    private BigDecimal merchantRate;
    private String shopName;
    private Integer shopStatus;
    private String idCardImg;
    private String licenseImg;
    private LocalDateTime banPublishUntil;
    private LocalDateTime forceCloseUntil;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
