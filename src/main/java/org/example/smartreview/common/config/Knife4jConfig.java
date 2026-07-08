package org.example.smartreview.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 中文注释：Knife4jConfig 属于全局配置模块，集中声明框架级 Bean 或安全策略，让业务模块复用统一基础设施。
 */
@Configuration
public class Knife4jConfig {
    @Bean
    public OpenAPI smartReviewOpenAPI(){
        return new OpenAPI()
                .info(new Info()
                .title("工程知识库与文档智能审查平台接口文档")
                .description("包含文件上传、知识库管理、图纸快查、专业问答、文档智能审查等接口")
                .version("1.0.0"));
    }
}
