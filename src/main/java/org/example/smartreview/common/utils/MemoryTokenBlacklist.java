package org.example.smartreview.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 内存实现的 Token 黑名单
 * 仅用于开发测试环境，生产环境不推荐（重启后丢失）
 */
/**
 * 中文注释：MemoryTokenBlacklist 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
@Slf4j
@Component
public class MemoryTokenBlacklist implements TokenBlacklist {

    /**
     * 存储 Token 及其过期时间戳
     */
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    /**
     * 定时清理过期 Token
     */
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor();

    public MemoryTokenBlacklist() {
        // 每分钟清理一次过期 Token
        cleaner.scheduleAtFixedRate(this::cleanExpiredTokens, 1, 1, TimeUnit.MINUTES);
    }

    @Override
    public boolean addToBlacklist(String token, long ttlSeconds) {
        long expireAt = System.currentTimeMillis() + ttlSeconds * 1000;
        blacklist.put(token, expireAt);
        log.debug("Token 已加入内存黑名单: {}, 过期时间: {}", maskToken(token), expireAt);
        return true;
    }

    @Override
    public boolean isBlacklisted(String token) {
        Long expireAt = blacklist.get(token);
        if (expireAt == null) {
            return false;
        }
        // 检查是否已过期
        if (expireAt < System.currentTimeMillis()) {
            blacklist.remove(token);
            return false;
        }
        return true;
    }

    @Override
    public boolean removeFromBlacklist(String token) {
        boolean removed = blacklist.remove(token) != null;
        if (removed) {
            log.debug("Token 已从内存黑名单移除: {}", maskToken(token));
        }
        return removed;
    }

    @Override
    public Set<String> getAllBlacklistedTokens() {
        // 返回当前黑名单的副本
        return Set.copyOf(blacklist.keySet());
    }

    /**
     * 清理已过期的 Token
     */
    private void cleanExpiredTokens() {
        long now = System.currentTimeMillis();
        blacklist.entrySet().removeIf(entry -> entry.getValue() < now);
        log.debug("清理过期 Token，当前黑名单大小: {}", blacklist.size());
    }

    /**
     * 脱敏 Token
     */
    private String maskToken(String token) {
        if (token == null || token.length() < 16) {
            return "***";
        }
        return token.substring(0, 8) + "..." + token.substring(token.length() - 8);
    }
}