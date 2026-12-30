package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.entity.NtfMessage;

import java.util.List;

public interface NotificationService {
    void send(Long userId, String title, String content, String type, String bizType, Long bizId);

    void sendToRoles(List<String> roleKeys, String title, String content, String type, String bizType, Long bizId);

    void sendToAdmins(String title, String content, String type, String bizType, Long bizId);

    PageResult<NtfMessage> page(long current, long size, Boolean unreadOnly);

    long unreadCount();

    void markRead(Long id);

    void markAllRead();
}
