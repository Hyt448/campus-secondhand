package com.campus.secondhand.dto;

import lombok.Data;

@Data
public class Result {
    private Integer code;
    private String msg;
    private Object data;

    public static Result ok(Object data) {
        Result r = new Result();
        r.setCode(200);
        r.setMsg("成功");
        r.setData(data);
        return r;
    }

    public static Result ok() {
        return ok(null);
    }

    public static Result fail(String msg) {
        Result r = new Result();
        r.setCode(400);
        r.setMsg(msg);
        return r;
    }
}
