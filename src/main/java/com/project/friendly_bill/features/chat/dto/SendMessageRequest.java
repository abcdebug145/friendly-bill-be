package com.project.friendly_bill.features.chat.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SendMessageRequest {
    @Size(max = 10000)
    private String content;

    /** TEXT, IMAGE, FILE */
    private String messageType = "TEXT";

    private String attachmentUrl;
}
