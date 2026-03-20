package com.example.websocket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.view.RedirectView;

@ControllerAdvice
public class ErrorControllerAdvice {

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public RedirectView handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        // 重定向到首页
        return new RedirectView("/");
    }
} 