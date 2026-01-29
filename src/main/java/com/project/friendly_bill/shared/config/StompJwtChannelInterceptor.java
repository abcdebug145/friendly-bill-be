package com.project.friendly_bill.shared.config;

import java.util.Collections;
import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import com.project.friendly_bill.shared.utils.TokenUtils;

import lombok.RequiredArgsConstructor;

/**
 * Xác thực JWT trên STOMP CONNECT (header Authorization: Bearer ...).
 */
@Component
@RequiredArgsConstructor
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private final TokenUtils tokenUtils;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            List<String> authHeaders = accessor.getNativeHeader("Authorization");
            if (authHeaders == null || authHeaders.isEmpty()) {
                throw new org.springframework.messaging.MessagingException("Missing Authorization header");
            }
            String header = authHeaders.get(0);
            if (!header.startsWith("Bearer ")) {
                throw new org.springframework.messaging.MessagingException("Invalid Authorization format");
            }
            String token = header.substring(7).trim();
            if (!tokenUtils.verifyToken(token)) {
                throw new org.springframework.messaging.MessagingException("Invalid or expired token");
            }
            String email = tokenUtils.extractUsername(token);
            if (email == null || email.isBlank()) {
                throw new org.springframework.messaging.MessagingException("Invalid token subject");
            }
            var principal = new UsernamePasswordAuthenticationToken(
                    email,
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
            accessor.setUser(principal);
        }

        return message;
    }
}
