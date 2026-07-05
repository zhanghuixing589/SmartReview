package org.example.smartreview.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class MybatisPlusConfigTests {

    @Autowired(required = false)
    private MybatisPlusInterceptor mybatisPlusInterceptor;

    @Test
    void registersPaginationInterceptorForPageTotals() {
        assertThat(mybatisPlusInterceptor).isNotNull();
        assertThat(mybatisPlusInterceptor.getInterceptors())
                .anyMatch(PaginationInnerInterceptor.class::isInstance);
    }
}
