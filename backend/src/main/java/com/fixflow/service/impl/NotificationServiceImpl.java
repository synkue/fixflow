package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.entity.NtfMessage;
import com.fixflow.entity.SysRole;
import com.fixflow.entity.SysUserRole;
import com.fixflow.mapper.NtfMessageMapper;
import com.fixflow.mapper.SysRoleMapper;
import com.fixflow.mapper.SysUserRoleMapper;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.NotificationService;
import com.fixflow.websocket.NotifyWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NtfMessageMapper messageMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final NotifyWebSocketHandler webSocketHandler;

    @Override
    public void send(Long userId, String title, String content, String type, String bizType, Long bizId) {
        if (userId == null) {
            return;
        }
        NtfMessage msg = new NtfMessage();
        msg.setUserId(userId);
        msg.setTitle(title);
        msg.setContent(content);
        msg.setType(type == null ? "SYSTEM" : type);
        msg.setBizType(bizType);
        msg.setBizId(bizId);
        msg.setIsRead(0);
        messageMapper.insert(msg);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", msg.getId());
        payload.put("title", title);
        payload.put("content", content);
        payload.put("type", msg.getType());
        payload.put("bizType", bizType);
        payload.put("bizId", bizId);
        payload.put("createdAt", OffsetDateTime.now().toString());
        webSocketHandler.sendToUser(userId, payload);
    }

    @Override
    public void sendToRoles(List<String> roleKeys, String title, String content, String type, String bizType, Long bizId) {
        if (roleKeys == null || roleKeys.isEmpty()) {
            return;
        }
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .in(SysRole::getRoleKey, roleKeys).eq(SysRole::getStatus, 1));
        if (roles.isEmpty()) {
            return;
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).toList();
        List<SysUserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getRoleId, roleIds));
        Set<Long> userIds = new LinkedHashSet<>();
        for (SysUserRole ur : userRoles) {
            userIds.add(ur.getUserId());
        }
        for (Long userId : userIds) {
            send(userId, title, content, type, bizType, bizId);
        }
    }

    @Override
    public void sendToAdmins(String title, String content, String type, String bizType, Long bizId) {
        sendToRoles(List.of("ADMIN", "BOSS"), title, content, type, bizType, bizId);
    }

    @Override
    public PageResult<NtfMessage> page(long current, long size, Boolean unreadOnly) {
        Long userId = SecurityUtils.userId();
        LambdaQueryWrapper<NtfMessage> wrapper = new LambdaQueryWrapper<NtfMessage>()
                .eq(NtfMessage::getUserId, userId)
                .orderByDesc(NtfMessage::getCreatedAt);
        if (Boolean.TRUE.equals(unreadOnly)) {
            wrapper.eq(NtfMessage::getIsRead, 0);
        }
        Page<NtfMessage> page = messageMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public long unreadCount() {
        Long userId = SecurityUtils.userId();
        return messageMapper.selectCount(new LambdaQueryWrapper<NtfMessage>()
                .eq(NtfMessage::getUserId, userId).eq(NtfMessage::getIsRead, 0));
    }

    @Override
    public void markRead(Long id) {
        Long userId = SecurityUtils.userId();
        NtfMessage msg = messageMapper.selectById(id);
        if (msg == null) {
            throw BizException.notFound("消息不存在");
        }
        if (!userId.equals(msg.getUserId())) {
            throw BizException.forbidden("无权操作他人消息");
        }
        msg.setIsRead(1);
        messageMapper.updateById(msg);
    }

    @Override
    public void markAllRead() {
        Long userId = SecurityUtils.userId();
        messageMapper.update(null, new LambdaUpdateWrapper<NtfMessage>()
                .eq(NtfMessage::getUserId, userId).eq(NtfMessage::getIsRead, 0)
                .set(NtfMessage::getIsRead, 1));
    }
}
