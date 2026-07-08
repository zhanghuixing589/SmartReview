package org.example.smartreview.common.utils;

import cn.hutool.core.exceptions.ValidateException;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTException;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.JWTSigner;
import cn.hutool.jwt.signers.JWTSignerUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 中文注释：JwtUtils 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
@Slf4j
@Component
public class JwtUtils {

    private static final String CLAIM_USER_ID = "userId";
    private static final String DEFAULT_SECRET = "smart-review-platform-jwt-secret-key-2026-for-dev-only";
    private static final long DEFAULT_EXPIRE_SECONDS = 86400L;

    private final String secretKey;
    private final long expireSeconds;
    private final boolean blacklistEnabled;
    private final TokenBlacklist tokenBlacklist;

    public JwtUtils(
            @Value("${jwt.secret:" + DEFAULT_SECRET + "}") String secretKey,
            @Value("${jwt.expire:" + DEFAULT_EXPIRE_SECONDS + "}") long expireSeconds,
            @Value("${jwt.blacklist.enabled:true}") boolean blacklistEnabled,
            TokenBlacklist tokenBlacklist
    ) {
        this.secretKey = StringUtils.hasText(secretKey) ? secretKey : DEFAULT_SECRET;
        this.expireSeconds = expireSeconds > 0 ? expireSeconds : DEFAULT_EXPIRE_SECONDS;
        this.blacklistEnabled = blacklistEnabled;
        this.tokenBlacklist = tokenBlacklist;
    }

    public String generateToken(Long userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, userId);
        return generateToken(username, claims);
    }

    public String generateToken(String subject, Map<String, Object> claims) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expireSeconds);
        JWT jwt = JWT.create()
                .setSubject(subject)
                .setIssuedAt(Date.from(now))
                .setExpiresAt(Date.from(expiresAt))
                .setSigner(signer());

        if (claims != null && !claims.isEmpty()) {
            jwt.addPayloads(claims);
        }

        return jwt.sign();
    }

    public boolean validateToken(String token) {
        return parseVerifiedToken(token, true) != null;
    }

    public String getSubject(String token) {
        JWT jwt = parseVerifiedToken(token, false);
        if (jwt == null) {
            return null;
        }
        Object subject = jwt.getPayload("sub");
        return subject == null ? null : subject.toString();
    }

    public Long getUserId(String token) {
        JWT jwt = parseVerifiedToken(token, false);
        if (jwt == null) {
            return null;
        }
        return toLong(jwt.getPayload(CLAIM_USER_ID));
    }

    public String getUsername(String token) {
        return getSubject(token);
    }

    public long getRemainingSeconds(String token) {
        JWT jwt = parseVerifiedToken(token, false);
        if (jwt == null) {
            return 0;
        }
        Date expiresAt = toDate(jwt.getPayload("exp"));
        if (expiresAt == null) {
            return 0;
        }
        long remainingMillis = expiresAt.getTime() - System.currentTimeMillis();
        return Math.max(0, (remainingMillis + 999) / 1000);
    }

    public boolean invalidateToken(String token) {
        JWT jwt = parseVerifiedToken(token, false);
        if (jwt == null) {
            return false;
        }
        long remainingSeconds = getRemainingSeconds(token);
        if (remainingSeconds <= 0) {
            return false;
        }
        if (!blacklistEnabled || tokenBlacklist == null) {
            return true;
        }
        return tokenBlacklist.addToBlacklist(token, remainingSeconds);
    }

    public boolean isTokenBlacklisted(String token) {
        if (!blacklistEnabled || tokenBlacklist == null || !StringUtils.hasText(token)) {
            return false;
        }
        return tokenBlacklist.isBlacklisted(token);
    }

    private JWT parseVerifiedToken(String token, boolean rejectBlacklisted) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        if (rejectBlacklisted && isTokenBlacklisted(token)) {
            return null;
        }
        try {
            JWT jwt = JWT.of(token).setSigner(signer());
            if (!jwt.verify()) {
                return null;
            }
            JWTValidator.of(jwt).validateDate();
            return jwt;
        } catch (JWTException | ValidateException | IllegalArgumentException e) {
            log.debug("JWT token validation failed: {}", e.getMessage());
            return null;
        }
    }

    private JWTSigner signer() {
        return JWTSignerUtil.hs256(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Date toDate(Object value) {
        if (value instanceof Date date) {
            return date;
        }
        if (value instanceof Number number) {
            long rawValue = number.longValue();
            long millis = rawValue < 10_000_000_000L ? rawValue * 1000 : rawValue;
            return new Date(millis);
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            try {
                long rawValue = Long.parseLong(text);
                long millis = rawValue < 10_000_000_000L ? rawValue * 1000 : rawValue;
                return new Date(millis);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
