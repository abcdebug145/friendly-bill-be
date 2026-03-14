package com.project.friendly_bill.features.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresenceEvent {
    private String type = "PRESENCE";
    private UUID groupId;
    private Set<UUID> onlineUserIds;
}
