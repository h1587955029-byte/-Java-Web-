package com.example.websocket.config;

import com.example.websocket.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 处理业务异常
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<Void>> handleRuntimeException(RuntimeException e) {
        log.error("Business error: {}", e.getMessage());
        return new ResponseEntity<>(
            ApiResponse.error(e.getMessage()),
            HttpStatus.BAD_REQUEST
        );
    }

    /**
     * 处理参数验证异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException e) {
        log.error("Validation error: {}", e.getMessage());
        return new ResponseEntity<>(
            ApiResponse.error(e.getMessage()),
            HttpStatus.BAD_REQUEST
        );
    }

    /**
     * 处理所有其他未捕获的异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("Unexpected error", e);
        
        String message = "服务器内部错误";
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        
        // 根据异常类型返回不同的错误信息
        if (e instanceof IllegalStateException) {
            message = e.getMessage();
            status = HttpStatus.BAD_REQUEST;
        }
        
        return new ResponseEntity<>(
            ApiResponse.error(message),
            status
        );
    }
} 