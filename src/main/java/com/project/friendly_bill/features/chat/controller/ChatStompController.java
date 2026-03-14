package com.project.friendly_bill.features.chat.controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import com.project.friendly_bill.features.chat.dto.EditMessageRequest;
import com.project.friendly_bill.features.chat.dto.SendMessageRequest;
import com.project.friendly_bill.features.chat.dto.TypingWsPayload;
import com.project.friendly_bill.features.chat.service.ChatService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class ChatStompController {

    private final ChatService chatService;

    @MessageMapping("/chat/send/{groupId}")
    public void send(
            @DestinationVariable UUID groupId,
            Principal principal,
            @Payload @Valid SendMessageRequest body) {
        chatService.send(principal.getName(), groupId, body);
    }

    @MessageMapping("/chat/edit/{groupId}/{messageId}")
    public void edit(
            @DestinationVariable UUID groupId,
            @DestinationVariable UUID messageId,
            Principal principal,
            @Payload @Valid EditMessageRequest body) {
        chatService.edit(principal.getName(), groupId, messageId, body);
    }

    @MessageMapping("/chat/delete/{groupId}/{messageId}")
    public void delete(
            @DestinationVariable UUID groupId,
            @DestinationVariable UUID messageId,
            Principal principal) {
        chatService.delete(principal.getName(), groupId, messageId);
    }

    @MessageMapping("/chat/read/{groupId}/{messageId}")
    public void read(
            @DestinationVariable UUID groupId,
            @DestinationVariable UUID messageId,
            Principal principal) {
        chatService.markRead(principal.getName(), groupId, messageId);
    }

    @MessageMapping("/chat/typing/{groupId}")
    public void typing(
            @DestinationVariable UUID groupId,
            Principal principal,
            @Payload TypingWsPayload body) {
        boolean typing = body != null && body.isTyping();
        chatService.broadcastTyping(principal.getName(), groupId, typing);
    }

    @MessageMapping("/chat/heartbeat/{groupId}")
    public void heartbeat(@DestinationVariable UUID groupId, Principal principal) {
        chatService.heartbeat(principal.getName(), groupId);
    }
}
