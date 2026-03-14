package com.project.friendly_bill.features.chat.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.project.friendly_bill.features.chat.dto.MessageResponse;
import com.project.friendly_bill.features.chat.service.ChatService;
import com.project.friendly_bill.shared.common.api.ApiResponse;
import com.project.friendly_bill.shared.exception.ErrorCode;
import com.project.friendly_bill.shared.exception.FBException;
import com.project.friendly_bill.shared.service.CloudinaryUploadService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/groups/{groupId}")
@RequiredArgsConstructor
public class ChatRestController {

    private final ChatService chatService;
    private final CloudinaryUploadService cloudinaryUploadService;

    @GetMapping("/messages")
    public ApiResponse<List<MessageResponse>> getMessages(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "30") int limit) {
        String email = authentication.getName();
        return ApiResponse.<List<MessageResponse>>builder()
                .data(chatService.getHistory(email, groupId, cursor, limit))
                .message("Messages fetched")
                .build();
    }

    @GetMapping("/presence")
    public ApiResponse<Set<UUID>> getPresence(Authentication authentication, @PathVariable UUID groupId) {
        String email = authentication.getName();
        return ApiResponse.<Set<UUID>>builder()
                .data(chatService.getOnlineUserIds(email, groupId))
                .message("Presence fetched")
                .build();
    }

    @PostMapping(value = "/messages/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> uploadAttachment(
            Authentication authentication,
            @PathVariable UUID groupId,
            @RequestParam("file") MultipartFile file) {
        String email = authentication.getName();
        chatService.assertMember(email, groupId);
        try {
            String url = cloudinaryUploadService.upload(file, "friendly-bill/chat/" + groupId);
            return ApiResponse.<Map<String, String>>builder()
                    .data(Map.of("url", url))
                    .message("Uploaded")
                    .build();
        } catch (IllegalArgumentException ex) {
            throw new FBException(ErrorCode.BAD_REQUEST);
        } catch (Exception ex) {
            throw new FBException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }
}
