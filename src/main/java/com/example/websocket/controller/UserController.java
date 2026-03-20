package com.example.websocket.controller;

import com.example.websocket.dto.UserRegistrationDTO;
import com.example.websocket.entity.User;
import com.example.websocket.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;
import com.example.websocket.dto.ApiResponse;

import java.util.List;
import java.util.Map;

@RestController  // 标记这是一个REST控制器，返回的数据会自动转换为JSON
@RequestMapping("/api/users")  // 控制器基础路径
@RequiredArgsConstructor
@Slf4j
public class UserController {
    
    private final UserService userService;
    
    /**
     * 获取所有用户接口
     * @return 所有用户列表
     * GET /api/users
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        try {
            log.info("Getting all users");
            List<User> users = userService.getAllUsers();
            log.info("Found {} users", users.size());
            return ResponseEntity.ok(ApiResponse.success(users));
        } catch (Exception e) {
            log.error("Failed to get users: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("获取用户列表失败"));
        }
    }
    
    @GetMapping("/{userId}")
    public ResponseEntity<User> getUser(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.getUser(userId));
    }
    
    /**
     * 用户注册接口
     * @param registrationDTO 包含用户名、密码、昵称的注册信息
     * @return 注册成功返回用户信息，失败返回错误信息
     * POST /api/users/register
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserRegistrationDTO registrationDTO) {
        try {
            User user = userService.createUser(registrationDTO);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", e.getMessage()));
        }
    }
    
    /**
     * 获取好友列表接口
     * @param userId 当前用户ID
     * @return 好友列表，失败返回错误信息
     * GET /api/users/{userId}/friends
     */
    @GetMapping("/{userId}/friends")
    public ResponseEntity<ApiResponse<List<User>>> getFriends(@PathVariable Long userId) {
        try {
            log.info("Getting friends for user: {}", userId);
            List<User> friends = userService.getFriends(userId);
            return ResponseEntity.ok(ApiResponse.success(friends));
        } catch (Exception e) {
            log.error("Failed to get friends: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 添加好友接口
     * @param userId 当前用户ID
     * @param friendId 要添加的好友ID
     * @return 添加成功返回200，失败返回错误信息
     * POST /api/users/{userId}/friends/{friendId}
     */
    @PostMapping("/{userId}/friends/{friendId}")
    public ResponseEntity<ApiResponse<List<User>>> addFriend(
            @PathVariable Long userId,
            @PathVariable Long friendId) {
        try {
            log.info("Adding friend relationship: {} -> {}", userId, friendId);
            userService.addFriend(userId, friendId);
            List<User> updatedFriends = userService.getFriends(userId);
            return ResponseEntity.ok(ApiResponse.success(updatedFriends));
        } catch (Exception e) {
            log.error("Failed to add friend: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 删除好友接口
     * @param userId 当前用户ID
     * @param friendId 要删除的好友ID
     * @return 删除成功返回200，失败返回错误信息
     * DELETE /api/users/{userId}/friends/{friendId}
     */
    @DeleteMapping("/{userId}/friends/{friendId}")
    public ResponseEntity<?> removeFriend(@PathVariable Long userId, @PathVariable Long friendId) {
        try {
            userService.removeFriend(userId, friendId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("message", e.getMessage()));
        }
    }
} 