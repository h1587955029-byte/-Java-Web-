package com.example.websocket.config;

import com.example.websocket.entity.User;
import com.example.websocket.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // 如果数据库为空，则初始化测试数据
            if (userRepository.count() == 0) {
                // 创建测试用户
                for (int i = 1; i <= 4; i++) {
                    User user = new User();
                    user.setUsername("user" + i);
                    user.setPassword(passwordEncoder.encode("123456"));
                    user.setNickname("用户" + i);
                    userRepository.save(user);
                }
            }
        };
    }
} 