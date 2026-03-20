package com.example.websocket.service;

import com.example.websocket.entity.Group;
import com.example.websocket.entity.GroupMember;
import com.example.websocket.entity.User;
import com.example.websocket.repository.GroupMemberRepository;
import com.example.websocket.repository.GroupRepository;
import com.example.websocket.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GroupService {
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    
    // 创建新群组
    @Transactional
    public Group createGroup(String name, Long creatorId, List<Long> memberIds) {
        // 验证创建者
        User creator = userRepository.findById(creatorId)
            .orElseThrow(() -> new RuntimeException("创建者不存在"));

        // 创建群组
        Group group = new Group();
        group.setName(name);
        group.setCreatorId(creatorId);
        group = groupRepository.save(group);

        // 添加创建者为群主
        GroupMember creatorMember = new GroupMember();
        creatorMember.setGroupId(group.getId());
        creatorMember.setUserId(creatorId);
        creatorMember.setRole(2); // 2表示群主
        groupMemberRepository.save(creatorMember);

        // 添加其他成员
        for (Long memberId : memberIds) {
            if (!memberId.equals(creatorId)) { // 跳过创建者
                GroupMember member = new GroupMember();
                member.setGroupId(group.getId());
                member.setUserId(memberId);
                member.setRole(0); // 0表示普通成员
                groupMemberRepository.save(member);
            }
        }

        return group;
    }
    
    // 添加群成员
    @Transactional
    public void addMember(Long groupId, Long userId) {
        // 检查是否已经是群成员
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            GroupMember member = new GroupMember();
            member.setGroupId(groupId);
            member.setUserId(userId);
            member.setRole(0);  // 0表示普通成员
            groupMemberRepository.save(member);
        }
    }
    
    // 获取用户所在的所有群组
    public List<Group> getUserGroups(Long userId) {
        return groupRepository.findGroupsByUserId(userId);
    }
    
    // 移除群成员
    @Transactional
    public void removeMember(Long groupId, Long userId) {
        groupMemberRepository.findByGroupIdAndUserId(groupId, userId)
            .ifPresent(groupMemberRepository::delete);
    }

    /**
     * 获取所有群组
     * @return 群组列表
     */
    @Transactional(readOnly = true)
    public List<Group> getAllGroups() {
        return groupRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<User> getGroupMembers(Long groupId) {
        List<GroupMember> groupMembers = groupMemberRepository.findByGroupId(groupId);
        return groupMembers.stream()
            .map(member -> userRepository.findById(member.getUserId())
                .orElseThrow(() -> new RuntimeException("用户不存在")))
            .collect(Collectors.toList());
    }

    @Transactional
    public void removeGroupMember(Long groupId, Long memberId) {
        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, memberId)
            .orElseThrow(() -> new RuntimeException("群组成员不存在"));
        groupMemberRepository.delete(member);
    }

    @Transactional
    public void leaveGroup(Long groupId) {
        // TODO: 获取当前用户ID
        Long currentUserId = 1L; // 临时写死，实际应该从SecurityContext获取
        groupMemberRepository.deleteByGroupIdAndUserId(groupId, currentUserId);
    }

    @Transactional
    public void dissolveGroup(Long groupId) {
        // TODO: 检查是否是群主
        groupMemberRepository.deleteByGroupId(groupId);
        groupRepository.deleteById(groupId);
    }
} 