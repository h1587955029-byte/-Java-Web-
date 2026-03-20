package com.example.websocket.service;

import com.example.websocket.entity.User;
import com.example.websocket.entity.UserFriend;
import com.example.websocket.repository.FriendRepository;
import com.example.websocket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FriendService {
    private final UserRepository userRepository;
    private final FriendRepository friendRepository;
    
    public List<User> getFriendList(Long userId) {
        return friendRepository.findFriendsByUserId(userId);
    }
    
    @Transactional
    public void addFriend(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new RuntimeException("不能添加自己为好友");
        }
        
        if (friendRepository.existsByUserIdAndFriendId(userId, friendId)) {
            throw new RuntimeException("已经是好友关系");
        }
        
        UserFriend friendship = new UserFriend();
        friendship.setUserId(userId);
        friendship.setFriendId(friendId);
        friendRepository.save(friendship);
    }
    
    @Transactional
    public void removeFriend(Long friendshipId) {
        friendRepository.deleteById(friendshipId);
    }
} 