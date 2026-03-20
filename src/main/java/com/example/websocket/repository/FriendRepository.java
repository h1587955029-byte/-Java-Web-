package com.example.websocket.repository;

import com.example.websocket.entity.User;
import com.example.websocket.entity.UserFriend;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FriendRepository extends JpaRepository<UserFriend, Long> {
    @Query("SELECT u FROM User u JOIN UserFriend f ON u.id = f.friendId WHERE f.userId = :userId")
    List<User> findFriendsByUserId(@Param("userId") Long userId);
    
    boolean existsByUserIdAndFriendId(Long userId, Long friendId);
} 