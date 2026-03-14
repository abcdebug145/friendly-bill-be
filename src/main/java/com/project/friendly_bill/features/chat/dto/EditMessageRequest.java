package com.project.friendly_bill.features.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EditMessageRequest {
    @NotBlank
    @Size(max = 10000)
    private String content;
}
