package org.example.smartreview.module.system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.example.smartreview.common.config.JwtAuthenticationFilter;
import org.example.smartreview.common.config.SecurityConfig;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.common.utils.MemoryTokenBlacklist;
import org.example.smartreview.module.system.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.example.smartreview.module.system.service.SysDictService;
import org.example.smartreview.module.system.service.SysMenuService;
import org.example.smartreview.module.system.service.SysRoleService;
import org.example.smartreview.module.system.service.SysUserService;

import static org.mockito.Mockito.when;

@WebMvcTest(properties = {
        "jwt.secret=smart-review-platform-test-secret-key",
        "jwt.expire=3600",
        "jwt.blacklist.enabled=false"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtUtils.class, MemoryTokenBlacklist.class})
class SystemModuleControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtils jwtUtils;

    @MockBean
    private SysUserService userService;

    @MockBean
    private SysRoleService roleService;

    @MockBean
    private SysMenuService menuService;

    @MockBean
    private SysDictService dictService;

    @MockBean
    private KnowledgeItemService knowledgeItemService;

    @Test
    void systemEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/system/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanGetCurrentUserWithRoleCode() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("alice");
        user.setRealName("Alice");
        user.setRoleCode("user");
        user.setStatus(1);
        when(userService.getUserByUsername("alice")).thenReturn(user);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtils.generateToken(1L, "alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("alice"))
                .andExpect(jsonPath("$.data.roleCode").value("user"));
    }

    @Test
    void authenticatedUserCanListSystemResources() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);

        mockMvc.perform(get("/api/system/users")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/system/roles")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/system/menus")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/system/dicts/types")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void authenticatedUserCanCreateAndUpdateSystemResources() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);

        mockMvc.perform(post("/api/system/users")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"reviewer","password":"secret123","realName":"Reviewer","roleCode":"reviewer","status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(put("/api/system/roles/10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCode":"reviewer","roleName":"Reviewer","status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/system/menus")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parentId":0,"menuCode":"system","menuName":"System","permissionCode":"system:view","sortNo":10}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/system/dicts/types")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dictCode":"review_status","dictName":"Review Status","status":1,"remark":"review workflow"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    private String bearerToken() {
        return "Bearer " + jwtUtils.generateToken(1L, "admin");
    }
}
