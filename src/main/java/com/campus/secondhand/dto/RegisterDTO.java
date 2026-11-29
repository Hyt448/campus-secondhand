package com.campus.secondhand.dto;

import lombok.Data;

@Data
public class RegisterDTO {
    private String username;
    private String password;
    private String name;
    private String phone;
    private String email;
    private String city;
    private Integer gender;
    private String bankAccount;
    private Integer role;
    private String captchaId;
    private String captchaCode;
    private String shopName;
    private String idCardImg;
    private String licenseImg;
}
