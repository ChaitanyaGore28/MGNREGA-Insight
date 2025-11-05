package org.example.mgnrega.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Service
public class CacheService {

    private final RedisTemplate<String, String> redis;
    private final ObjectMapper mapper;
    private final Duration ttl = Duration.ofMinutes(30);

    public CacheService(RedisTemplate<String, String> redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    // district-month cache key
    private String dKey(String code, String finYear, String month) {
        return String.format("district:%s:%s:%s", code, finYear, month);
    }

    public void cacheDistrictMonth(String code, String finYear, String month, Map<String, Object> payload) {
        try {
            String key = dKey(code, finYear, month);
            String json = mapper.writeValueAsString(payload);
            if (redis != null) {
                redis.opsForValue().set(key, json, ttl);
            }
        } catch (Exception ignored) {}
    }

    public Object getDistrictMonthCache(String code, String finYear, String month) {
        try {
            String key = dKey(code, finYear, month);
            if (redis != null) {
                String json = redis.opsForValue().get(key);
                if (json != null && !json.isBlank()) {
                    return mapper.readValue(json, new TypeReference<Map<String,Object>>() {});
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    // state-month cache
    private String sKey(String state, String finYear, String month) {
        return String.format("state:%s:%s:%s", state, finYear, month);
    }
    public void cacheStateMonth(String state, String finYear, String month, Map<String,Object> payload) {
        try {
            String key = sKey(state, finYear, month);
            String json = mapper.writeValueAsString(payload);
            if (redis != null) redis.opsForValue().set(key, json, ttl);
        } catch (Exception ignored) {}
    }
    public Object getStateMonthCache(String state, String finYear, String month) {
        try {
            String key = sKey(state, finYear, month);
            if (redis != null) {
                String json = redis.opsForValue().get(key);
                if (json != null && !json.isBlank()) return mapper.readValue(json, new TypeReference<Map<String,Object>>() {});
            }
        } catch (Exception ignored) {}
        return null;
    }
}
