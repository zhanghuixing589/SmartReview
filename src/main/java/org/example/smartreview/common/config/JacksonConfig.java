package org.example.smartreview.common.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 中文注释：JacksonConfig 属于全局配置模块，集中声明框架级 Bean 或安全策略，让业务模块复用统一基础设施。
 */
@Configuration
public class JacksonConfig {
    //JSON响应的Long类型数据转为String，避免前端精度丢失
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer longToStringCustomizer() {
        return builder -> builder.serializerByType(Long.class, ToStringSerializer.instance);
    }
}
