package com.smartagent.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.*;

@Profile("redis")
@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private static final Logger log = LoggerFactory.getLogger(ConversationController.class);
    private static final String KEY_PREFIX = "agent:conversation:";

    private final StringRedisTemplate redis;

    public ConversationController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * GET /api/conversations — 列出所有活跃会话
     */
    @GetMapping
    public List<Map<String, String>> listConversations() {
        Set<String> keys = redis.keys(KEY_PREFIX + "*");
        if (keys == null) return List.of();

        List<Map<String, String>> result = new ArrayList<>();
        for (String key : keys) {
            String id = key.replace(KEY_PREFIX, "");
            Long ttl = redis.getExpire(key);
            Map<String, String> info = new LinkedHashMap<>();
            info.put("id", id);
            info.put("ttlSeconds", ttl != null ? String.valueOf(ttl) : "-1");
            result.add(info);
        }
        result.sort((a, b) -> b.get("id").compareTo(a.get("id")));
        return result;
    }

    /**
     * POST /api/conversations — 创建新会话
     */
    @PostMapping
    public Map<String, String> createConversation() {
        String id = UUID.randomUUID().toString().substring(0, 8);
        // 初始化空消息列表
        redis.opsForValue().set(KEY_PREFIX + id, "[]", Duration.ofMinutes(30));
        Map<String, String> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", "created");
        return result;
    }

    /**
     * DELETE /api/conversations/{id} — 删除会话
     */
    @DeleteMapping("/{id}")
    public Map<String, String> deleteConversation(@PathVariable String id) {
        redis.delete(KEY_PREFIX + id);
        Map<String, String> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", "deleted");
        return result;
    }

    /**
     * GET /api/conversations/{id}/messages — 获取会话消息
     */
    @GetMapping("/{id}/messages")
    public String getMessages(@PathVariable String id) {
        return redis.opsForValue().get(KEY_PREFIX + id);
    }
}
