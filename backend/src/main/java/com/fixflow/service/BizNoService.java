package com.fixflow.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 业务单号生成：使用 Redis 原子自增保证并发安全，键按日期分片。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BizNoService {
    private final StringRedisTemplate redisTemplate;

    public String next(String prefix, int width) {
        String date = DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now());
        String key = "fixflow:seq:" + prefix + ":" + date;
        try {
            Long seq = redisTemplate.opsForValue().increment(key);
            if (seq != null) {
                if (seq == 1L) {
                    redisTemplate.expire(key, Duration.ofDays(3));
                }
                return prefix + date + String.format("%0" + width + "d", seq);
            }
        } catch (Exception e) {
            log.warn("Redis 单号生成降级: {}", e.getMessage());
        }
        return prefix + date + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
