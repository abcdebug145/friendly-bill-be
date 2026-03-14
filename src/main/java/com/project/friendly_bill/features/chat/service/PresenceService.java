package com.project.friendly_bill.features.chat.service;

import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PresenceService {

    private static final Duration PRESENCE_TTL = Duration.ofSeconds(35);

    private final RedisTemplate<Object, Object> redisTemplate;

    private static String key(UUID groupId, UUID userId) {
        return "presence:g:" + groupId + ":u:" + userId;
    }

    public void heartbeat(UUID groupId, UUID userId) {
        redisTemplate.opsForValue().set(key(groupId, userId), "1", PRESENCE_TTL);
    }

    public Set<UUID> getOnlineUserIds(UUID groupId) {
        Set<Object> keys = redisTemplate.keys("presence:g:" + groupId + ":u:*");
        if (keys == null || keys.isEmpty()) {
            return Collections.emptySet();
        }
        Set<UUID> out = new HashSet<>();
        String prefix = "presence:g:" + groupId + ":u:";
        for (Object k : keys) {
            String ks = k.toString();
            if (ks.startsWith(prefix)) {
                try {
                    out.add(UUID.fromString(ks.substring(prefix.length())));
                } catch (IllegalArgumentException ignored) {
                    // skip malformed key
                }
            }
        }
        return out;
    }
}
