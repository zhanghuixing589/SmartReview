package org.example.smartreview.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.Principal;
import java.util.Set;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.common.utils.TokenBlacklist;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.service.SysUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.Mockito.when;

@WebMvcTest(controllers = SecurityConfigTests.TestEndpoints.class, properties = {
        "jwt.secret=smart-review-platform-test-secret-key",
        "jwt.expire=3600",
        "jwt.blacklist.enabled=false"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtUtils.class, SecurityConfigTests.TestBeans.class})
class SecurityConfigTests {

    private final MockMvc mockMvc;
    private final JwtUtils jwtUtils;

    @MockBean
    private SysUserService sysUserService;

    @Autowired
    SecurityConfigTests(MockMvc mockMvc, JwtUtils jwtUtils) {
        this.mockMvc = mockMvc;
        this.jwtUtils = jwtUtils;
    }

    @Test
    void protectedEndpointRejectsRequestsWithoutBearerToken() throws Exception {
        mockMvc.perform(get("/api/system/test/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointAcceptsValidBearerToken() throws Exception {
        String token = jwtUtils.generateToken(1001L, "alice");
        SysUser user = new SysUser();
        user.setId(1001L);
        user.setUsername("alice");
        user.setStatus(1);
        when(sysUserService.getUserByUsername("alice")).thenReturn(user);

        mockMvc.perform(get("/api/system/test/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("alice"));
    }

    @RestController
    static class TestEndpoints {

        @GetMapping("/api/system/test/me")
        String me(Principal principal) {
            return principal.getName();
        }
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        TestEndpoints testEndpoints() {
            return new TestEndpoints();
        }

        @Bean
        @Primary
        TokenBlacklist tokenBlacklist() {
            return new TokenBlacklist() {
                @Override
                public boolean addToBlacklist(String token, long ttlSeconds) {
                    return true;
                }

                @Override
                public boolean isBlacklisted(String token) {
                    return false;
                }

                @Override
                public boolean removeFromBlacklist(String token) {
                    return true;
                }

                @Override
                public Set<String> getAllBlacklistedTokens() {
                    return Set.of();
                }
            };
        }
    }
}
