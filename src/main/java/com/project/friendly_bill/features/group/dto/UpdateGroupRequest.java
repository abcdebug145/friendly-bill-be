package com.project.friendly_bill.features.group.dto;

import lombok.Data;

@Data
public class UpdateGroupRequest {
    private String name;
    private String description;
    private String avatarUrl;
}
