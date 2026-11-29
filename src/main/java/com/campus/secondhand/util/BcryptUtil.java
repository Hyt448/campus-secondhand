package com.campus.secondhand.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class BcryptUtil {
    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // 加密
    public static String encode(String rawPwd) {
        return encoder.encode(rawPwd);
    }
    // 校验
    public static boolean match(String rawPwd, String dbPwd) {
        return encoder.matches(rawPwd, dbPwd);
    }
}