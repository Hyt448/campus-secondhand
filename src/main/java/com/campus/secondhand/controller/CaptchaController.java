package com.campus.secondhand.controller;

import com.campus.secondhand.dto.Result;
import com.campus.secondhand.util.CaptchaUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/captcha")
public class CaptchaController {

    @GetMapping
    public Result captcha() {
        return Result.ok(CaptchaUtil.generate());
    }
}
