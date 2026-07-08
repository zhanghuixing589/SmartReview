package org.example.smartreview.common.utils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 实现的 Token 黑名单
 *
 */
/**
 * 中文注释：RedisTokenBlacklist 属于公共工具模块，提供可复用的无状态工具方法，避免业务代码重复实现底层细节。
 */
@Slf4j
@Component
@Primary
@RequiredArgsConstructor
public class RedisTokenBlacklist implements TokenBlacklist{
    private static final String BLACKLIST_KEY_PREFIX = "jwt:blacklist:";
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean addToBlacklist(String token,long ttlSeconds){
        try{
            String key = BLACKLIST_KEY_PREFIX + token;
            //使用token作为key，过期时间与token有效期一致
            stringRedisTemplate.opsForValue().set(key,"blacklist",ttlSeconds, TimeUnit.SECONDS);

            log.debug("Token已加入黑名单：{}",maskToken(token));
            return true;
        }catch (Exception e){
            log.error("将Token加入黑名单失败：{}",e.getMessage());
            return false;
        }
    }

    @Override
    public boolean isBlacklisted(String token){
        try{
            String key = BLACKLIST_KEY_PREFIX+token;
            Boolean exists = stringRedisTemplate.hasKey(key);
            if (Boolean.TRUE.equals(exists)){
                log.debug("Token在黑名单中：{}",maskToken(token));
                return true;
            }
            return false;
        }catch (Exception e){
            log.error("检查Token黑名单状态失败：{}",e.getMessage());
            return false;
        }
    }

    @Override
    public boolean removeFromBlacklist(String token){
        try{
            String key = BLACKLIST_KEY_PREFIX+token;
            Boolean deleted = stringRedisTemplate.delete(key);
            if (Boolean.TRUE.equals(deleted)){
                log.debug("Token已从黑名单移除：{}",maskToken(token));
                return true;
            }
            return false;
        }catch (Exception e){
            log.error("从黑名单移除Token失败：{}",e.getMessage());
            return false;
        }
    }

    @Override
    public Set<String> getAllBlacklistedTokens(){
        log.warn("获取所有黑名单Token可能影响性能");
        return Set.of();
    }

    /*脱敏-日志*/
    private String maskToken(String token){
        if (token == null || token.length() <16){
            return "***";
        }
        return token.substring(0,8)+"..."+token.substring(token.length() - 8);
    }

}
