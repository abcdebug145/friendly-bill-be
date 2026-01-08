package com.project.friendly_bill.features.group.dto;

import java.time.ZonedDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GroupResponse {
    private UUID id;
    private String name;
    private String description;
    private String avatarUrl;
    private UUID createdBy;
    private Boolean isActive;
    private ZonedDateTime createdAt;
    private long memberCount;
}
