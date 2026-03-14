package com.project.friendly_bill.features.chat.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.project.friendly_bill.features.chat.dto.EditMessageRequest;
import com.project.friendly_bill.features.chat.dto.MessageResponse;
import com.project.friendly_bill.features.chat.dto.SendMessageRequest;

public interface ChatService {

    MessageResponse send(String userEmail, UUID groupId, SendMessageRequest request);

    MessageResponse edit(String userEmail, UUID groupId, UUID messageId, EditMessageRequest request);

    void delete(String userEmail, UUID groupId, UUID messageId);

    void markRead(String userEmail, UUID groupId, UUID messageId);

    List<MessageResponse> getHistory(String userEmail, UUID groupId, String cursorIso, int limit);

    void assertMember(String userEmail, UUID groupId);

    void broadcastTyping(String userEmail, UUID groupId, boolean typing);

    void heartbeat(String userEmail, UUID groupId);

    Set<UUID> getOnlineUserIds(String userEmail, UUID groupId);
}
