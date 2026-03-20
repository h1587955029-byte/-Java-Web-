package com.example.websocket.repository;

import com.example.websocket.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    List<User> findAll();
    
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.friends WHERE u.id = :userId")
    Optional<User> findByIdWithFriends(@Param("userId") Long userId);

    @Query("SELECT DISTINCT f FROM User u JOIN u.friends f WHERE u.id = :userId")
    List<User> findFriendsByUserId(@Param("userId") Long userId);
} 