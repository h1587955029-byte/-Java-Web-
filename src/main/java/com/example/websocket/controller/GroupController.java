package com.example.websocket.controller;

import com.example.websocket.entity.Group;
import com.example.websocket.entity.GroupMember;
import com.example.websocket.entity.User;
import com.example.websocket.service.GroupService;
import com.example.websocket.model.ApiResponse;
import com.example.websocket.common.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {
    private final GroupService groupService;
    
    /**
     * 创建群组接口
     * @param request 包含群组名称和创建者ID的请求体
     * @return 创建成功返回群组信息，失败返回错误信息
     * POST /api/groups
     * 请求体示例: {"name": "群组名称", "creatorId": 1}
     */
    @PostMapping
    public Result createGroup(@RequestBody CreateGroupRequest request) {
        try {
            log.info("Creating group: {}", request);
            Group group = groupService.createGroup(request.getName(), request.getCreatorId(), request.getMemberIds());
            return Result.success(group);
        } catch (Exception e) {
            log.error("Failed to create group", e);
            return Result.error("创建群聊失败: " + e.getMessage());
        }
    }
    
    /**
     * 添加群成员接口
     * @param groupId 群组ID
     * @param request 包含用户ID的请求体
     * @return 添加成功返回200，失败返回错误信息
     * POST /api/groups/{groupId}/members
     * 请求体示例: {"userId": 1}
     */
    @PostMapping("/{groupId}/members")
    public ResponseEntity<Void> addMember(@PathVariable Long groupId, @RequestBody Map<String, Object> request) {
        Long userId = Long.valueOf(request.get("userId").toString());
        groupService.addMember(groupId, userId);
        return ResponseEntity.ok().build();
    }
    
    /**
     * 移除群成员接口
     * @param groupId 群组ID
     * @param userId 要移除的用户ID
     * @return 移除成功返回200，失败返回错误信息
     * DELETE /api/groups/{groupId}/members/{userId}
     */
    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<Void> removeMember(@PathVariable Long groupId, @PathVariable Long userId) {
        groupService.removeMember(groupId, userId);
        return ResponseEntity.ok().build();
    }
    
    /**
     * 获取用户所在的群组列表
     * @param userId 用户ID
     * @return 群组列表，失败返回错误信息
     * GET /api/groups/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Group>> getUserGroups(@PathVariable Long userId) {
        List<Group> groups = groupService.getUserGroups(userId);
        return ResponseEntity.ok(groups);
    }

    @GetMapping
    public ResponseEntity<?> getAllGroups() {
        try {
            List<Group> groups = groupService.getAllGroups();
            return ResponseEntity.ok(new ApiResponse(true, "获取群组列表成功", groups));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse(false, "获取群组列表失败"));
        }
    }

    @GetMapping("/{groupId}/members")
    public Result getGroupMembers(@PathVariable Long groupId) {
        try {
            List<User> members = groupService.getGroupMembers(groupId);
            return Result.success(members);
        } catch (Exception e) {
            log.error("获取群组成员失败", e);
            return Result.error("获取群组成员失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{groupId}/members/{memberId}")
    public Result removeGroupMember(@PathVariable Long groupId, @PathVariable Long memberId) {
        try {
            groupService.removeGroupMember(groupId, memberId);
            return Result.success();
        } catch (Exception e) {
            log.error("移除群组成员失败", e);
            return Result.error("移除群组成员失败: " + e.getMessage());
        }
    }

    @PostMapping("/{groupId}/leave")
    public Result leaveGroup(@PathVariable Long groupId) {
        try {
            groupService.leaveGroup(groupId);
            return Result.success();
        } catch (Exception e) {
            log.error("退出群组失败", e);
            return Result.error("退出群组失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/{groupId}")
    public Result dissolveGroup(@PathVariable Long groupId) {
        try {
            groupService.dissolveGroup(groupId);
            return Result.success();
        } catch (Exception e) {
            log.error("解散群组失败", e);
            return Result.error("解散群组失败: " + e.getMessage());
        }
    }
}

@Data
class CreateGroupRequest {
    private String name;
    private Long creatorId;
    private List<Long> memberIds;
} 