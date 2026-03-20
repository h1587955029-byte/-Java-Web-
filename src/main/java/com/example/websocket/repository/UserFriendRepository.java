package com.example.websocket.repository;

import com.example.websocket.entity.User;
import com.example.websocket.entity.UserFriend;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserFriendRepository extends JpaRepository<UserFriend, Long> {
    
    @Query("SELECT DISTINCT u FROM User u, UserFriend uf WHERE uf.userId = :userId AND u.id = uf.friendId")
    List<User> findFriendsByUserId(@Param("userId") Long userId);
    
    boolean existsByUserIdAndFriendId(Long userId, Long friendId);
    
    void deleteByUserIdAndFriendId(Long userId, Long friendId);
} 