package com.example.websocket.service;

import com.example.websocket.dto.UserRegistrationDTO;
import com.example.websocket.entity.User;
import com.example.websocket.entity.UserFriend;
import com.example.websocket.repository.UserRepository;
import com.example.websocket.repository.UserFriendRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserService {
    
    private final UserRepository userRepository;
    private final UserFriendRepository userFriendRepository;
    private final PasswordEncoder passwordEncoder;
    
    /**
     * 获取所有用户
     * @return 所有用户列表
     */
    public List<User> getAllUsers() {
        log.info("Getting all users from database");
        List<User> users = userRepository.findAll();
        log.info("Found {} users in database", users.size());
        return users;
    }
    
    /**
     * 获取用户的好友列表
     * @param userId 用户ID
     * @return 好友列表
     */
    @Transactional(readOnly = true)
    public List<User> getFriends(Long userId) {
        log.info("Getting friends for user: {}", userId);
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 获取所有好友
        Set<User> allFriends = new HashSet<>(user.getFriends());
        
        log.info("Found {} friends", allFriends.size());
        return new ArrayList<>(allFriends);
    }
    
    /**
     * 添加好友关系
     * @param userId 用户ID
     * @param friendId 好友ID
     */
    @Transactional
    public void addFriend(Long userId, Long friendId) {
        log.info("Adding friend relationship: {} -> {}", userId, friendId);
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
            
        User friend = userRepository.findById(friendId)
            .orElseThrow(() -> new IllegalArgumentException("好友不存在"));

        // 直接添加好友关系
        user.addFriend(friend);
        
        // 保存更改
        userRepository.save(user);
        userRepository.save(friend);
        
        log.info("Friend relationship added successfully");
    }
    
    /**
     * 删除好友关系
     * @param userId 用户ID
     * @param friendId 好友ID
     */
    @Transactional
    public void removeFriend(Long userId, Long friendId) {
        log.info("Removing friend relationship: {} -> {}", userId, friendId);
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
            
        User friend = userRepository.findById(friendId)
            .orElseThrow(() -> new IllegalArgumentException("好友不存在"));

        // 移除双向好友关系
        user.removeFriend(friend);
        friend.removeFriend(user);
        
        userRepository.save(user);
        userRepository.save(friend);
        
        log.info("Friend relationship removed successfully");
    }
    
    // 用户登录
    public User login(String username, String password) {
        log.info("Attempting login for username: {}", username);
        
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
            
        // 直接比较密码字符串
        if (!password.equals(user.getPassword())) {
            throw new RuntimeException("密码错误");
        }
        
        return user;
    }
    
    // 用户注册
    @Transactional
    public User createUser(UserRegistrationDTO registrationDTO) {
        // 检查用户名是否已存在
        if (userRepository.findByUsername(registrationDTO.getUsername()).isPresent()) {
            throw new RuntimeException("用户名已存在");
        }
        
        // 创建新用户（使用明文密码）
        User user = new User();
        user.setUsername(registrationDTO.getUsername());
        user.setPassword(registrationDTO.getPassword());  // 直接存储明文密码
        user.setNickname(registrationDTO.getNickname());
        
        return userRepository.save(user);
    }
    
    /**
     * 验证用户登录
     * @param username 用户名
     * @param password 密码
     * @return 如果验证成功返回用户对象，否则返回null
     */
    public User authenticate(String username, String password) {
        return userRepository.findByUsername(username)
            .filter(user -> passwordEncoder.matches(password, user.getPassword()))
            .orElse(null);
    }

    /**
     * 根据用户名查找用户
     * @param username 用户名
     * @return 用户对象
     */
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
            .orElse(null);
    }

    public User getUser(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("用户不存在"));
    }
} 