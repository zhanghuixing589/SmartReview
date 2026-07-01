package org.example.smartreview.common.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class JwtUtilsTests {

    private static final String SECRET = "smart-review-platform-test-secret-key";

    @Test
    void generatedTokenCanBeParsedAndValidated() {
        var blacklist = new FakeTokenBlacklist();
        var jwtUtils = new JwtUtils(SECRET, 3600, true, blacklist);

        var token = jwtUtils.generateToken(12L, "alice");

        assertThat(jwtUtils.validateToken(token)).isTrue();
        assertThat(jwtUtils.getUserId(token)).isEqualTo(12L);
        assertThat(jwtUtils.getUsername(token)).isEqualTo("alice");
        assertThat(jwtUtils.getSubject(token)).isEqualTo("alice");
        assertThat(jwtUtils.getRemainingSeconds(token)).isBetween(1L, 3600L);
    }

    @Test
    void invalidatedTokenIsRejectedAndStoredWithRemainingTtl() {
        var blacklist = new FakeTokenBlacklist();
        var jwtUtils = new JwtUtils(SECRET, 3600, true, blacklist);
        var token = jwtUtils.generateToken(7L, "bob");

        assertThat(jwtUtils.invalidateToken(token)).isTrue();

        assertThat(blacklist.isBlacklisted(token)).isTrue();
        assertThat(blacklist.ttlSeconds(token)).isBetween(1L, 3600L);
        assertThat(jwtUtils.validateToken(token)).isFalse();
        assertThat(jwtUtils.isTokenBlacklisted(token)).isTrue();
    }

    @Test
    void blacklistCanBeDisabledForValidation() {
        var blacklist = new FakeTokenBlacklist();
        var jwtUtils = new JwtUtils(SECRET, 3600, false, blacklist);
        var token = jwtUtils.generateToken(3L, "carol");

        blacklist.addToBlacklist(token, 3600);

        assertThat(jwtUtils.validateToken(token)).isTrue();
        assertThat(jwtUtils.isTokenBlacklisted(token)).isFalse();
    }

    @Test
    void malformedTokenIsRejected() {
        var jwtUtils = new JwtUtils(SECRET, 3600, true, new FakeTokenBlacklist());

        assertThat(jwtUtils.validateToken("not-a-jwt")).isFalse();
        assertThat(jwtUtils.getUserId("not-a-jwt")).isNull();
        assertThat(jwtUtils.getRemainingSeconds("not-a-jwt")).isZero();
        assertThat(jwtUtils.invalidateToken("not-a-jwt")).isFalse();
    }

    private static class FakeTokenBlacklist implements TokenBlacklist {

        private final ConcurrentHashMap<String, Long> ttlByToken = new ConcurrentHashMap<>();

        @Override
        public boolean addToBlacklist(String token, long ttlSeconds) {
            ttlByToken.put(token, ttlSeconds);
            return true;
        }

        @Override
        public boolean isBlacklisted(String token) {
            return ttlByToken.containsKey(token);
        }

        @Override
        public boolean removeFromBlacklist(String token) {
            return ttlByToken.remove(token) != null;
        }

        @Override
        public Set<String> getAllBlacklistedTokens() {
            return Set.copyOf(ttlByToken.keySet());
        }

        private long ttlSeconds(String token) {
            return ttlByToken.getOrDefault(token, 0L);
        }
    }
}
