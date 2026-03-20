package com.example.websocket.common;

import lombok.Data;

@Data
public class Result {
    private boolean success;
    private String message;
    private Object data;

    private Result(boolean success, String message, Object data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static Result success() {
        return new Result(true, "操作成功", null);
    }

    public static Result success(Object data) {
        return new Result(true, "操作成功", data);
    }

    public static Result success(String message, Object data) {
        return new Result(true, message, data);
    }

    public static Result error(String message) {
        return new Result(false, message, null);
    }

    public static Result error(String message, Object data) {
        return new Result(false, message, data);
    }
} 