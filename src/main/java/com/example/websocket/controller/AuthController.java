package com.example.websocket.controller;

import com.example.websocket.dto.LoginDTO;
import com.example.websocket.dto.UserRegistrationDTO;
import com.example.websocket.entity.User;
import com.example.websocket.service.UserService;
import com.example.websocket.common.Result;
import lombok.RequiredArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public Result login(@RequestBody LoginRequest request) {
        try {
            log.info("Login attempt for username: {}", request.getUsername());
            User user = userService.login(request.getUsername(), request.getPassword());
            if (user != null) {
                return Result.success(user);
            }
            return Result.error("用户名或密码错误");
        } catch (Exception e) {
            log.error("Login failed", e);
            return Result.error("登录失败: " + e.getMessage());
        }
    }
    
    @PostMapping("/register")
    public Result register(@RequestBody UserRegistrationDTO registrationDTO) {
        try {
            log.info("Registration attempt for username: {}", registrationDTO.getUsername());
            User user = userService.createUser(registrationDTO);
            return Result.success(user);
        } catch (Exception e) {
            log.error("Registration failed: {}", e.getMessage());
            return Result.error("注册失败: " + e.getMessage());
        }
    }
}

@Data
class LoginRequest {
    private String username;
    private String password;
} 