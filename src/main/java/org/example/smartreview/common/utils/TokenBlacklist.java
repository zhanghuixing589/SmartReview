package org.example.smartreview.common.utils;

import java.util.Set;

/**
 * Token 黑名单接口
 * 支持多种存储实现（Redis、内存、数据库等）
 */
/**
 * 中文注释：TokenBlacklist 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
public interface TokenBlacklist {
    /**
     * 将 Token 加入黑名单
     *
     * @param token JWT Token
     * @param ttlSeconds 过期时间（秒），通常与 Token 有效期一致
     * @return true 如果添加成功
     */
    boolean addToBlacklist(String token, long ttlSeconds);

    /**
     * 检查 Token 是否在黑名单中
     *
     * @param token JWT Token
     * @return true 如果在黑名单中
     */
    boolean isBlacklisted(String token);
    /**
     * 从黑名单中移除 Token
     *
     * @param token JWT Token
     * @return true 如果移除成功
     */
    boolean removeFromBlacklist(String token);

    /**
     * 获取黑名单中所有 Token（用于监控）
     *
     * @return Token 集合
     */
    Set<String> getAllBlacklistedTokens();
}
