package com.project.friendly_bill.features.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Broadcast trên /topic/group.{id} cho MESSAGE | EDIT | DELETE */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatWsEnvelope {
    private String type;
    private MessageResponse message;
    private java.util.UUID deletedMessageId;
}
