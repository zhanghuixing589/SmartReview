package org.example.smartreview.module.system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.example.smartreview.common.config.JwtAuthenticationFilter;
import org.example.smartreview.common.config.JacksonConfig;
import org.example.smartreview.common.config.SecurityConfig;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.common.utils.MemoryTokenBlacklist;
import org.example.smartreview.module.system.entity.SysDictItem;
import org.example.smartreview.module.system.entity.SysDictType;
import org.example.smartreview.module.system.entity.SysMenu;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.dto.CurrentUserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.example.smartreview.module.knowledge.service.KnowledgeItemService;
import org.example.smartreview.module.search.service.DrawingSearchService;
import org.example.smartreview.module.search.service.SearchHistoryService;
import org.example.smartreview.module.system.service.SysDictService;
import org.example.smartreview.module.system.service.SysMenuService;
import org.example.smartreview.module.system.service.SysRoleService;
import org.example.smartreview.module.system.service.SysUserService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebMvcTest(properties = {
        "jwt.secret=smart-review-platform-test-secret-key",
        "jwt.expire=3600",
        "jwt.blacklist.enabled=false"
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtUtils.class, MemoryTokenBlacklist.class, JacksonConfig.class})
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

    @MockBean
    private DrawingSearchService drawingSearchService;

    @MockBean
    private SearchHistoryService searchHistoryService;

    @Test
    void systemEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/system/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanGetCurrentUserWithPermissions() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("alice");
        user.setRealName("Alice");
        user.setRoleCode("business_user");
        user.setStatus(1);
        when(userService.getUserByUsername("alice")).thenReturn(user);

        SysMenu documentReview = new SysMenu();
        documentReview.setMenuCode("documentReview");
        documentReview.setMenuName("文档智能审查");
        documentReview.setPermissionCode("document:review:use");
        documentReview.setSortNo(200);
        when(userService.getCurrentUserProfile("alice")).thenReturn(new CurrentUserResponse(
                1L,
                "alice",
                "Alice",
                "business_user",
                "业务用户",
                List.of(documentReview),
                List.of("document:review:use")
        ));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtils.generateToken(1L, "alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("alice"))
                .andExpect(jsonPath("$.data.roleCode").value("business_user"))
                .andExpect(jsonPath("$.data.roleName").value("业务用户"))
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("document:review:use"))
                .andExpect(jsonPath("$.data.menus[0].menuCode").value("documentReview"));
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

    @Test
    void authenticatedAdminCanDeleteUserThroughUserService() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(userService.deleteUser(2L)).thenReturn(true);

        mockMvc.perform(delete("/api/system/users/2")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));

        verify(userService).deleteUser(2L);
    }

    @Test
    void authenticatedAdminCanReadAndAssignRoleMenus() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(roleService.listRoleMenuIds(2L)).thenReturn(List.of(10L, 20L));
        when(roleService.assignRoleMenus(eq(2L), eq(List.of(10L, 30L)))).thenReturn(true);

        mockMvc.perform(get("/api/system/roles/2/menus")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0]").value(10))
                .andExpect(jsonPath("$.data[1]").value(20));

        mockMvc.perform(put("/api/system/roles/2/menus")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuIds":[10,30]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(true));

        verify(roleService).listRoleMenuIds(2L);
        verify(roleService).assignRoleMenus(2L, List.of(10L, 30L));
    }

    @Test
    void authenticatedUserCanQueryAndManageHierarchicalDictionaryTypes() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);

        SysDictType parent = new SysDictType();
        parent.setId(9L);
        parent.setDictCode("business");
        parent.setDictName("业务字典");
        parent.setStatus(1);

        SysDictType child = new SysDictType();
        child.setId(10L);
        child.setParentId(9L);
        child.setDictCode("business_sub");
        child.setDictName("业务子字典");
        child.setStatus(1);

        when(dictService.pageTypes("business", null, null, 1, 10)).thenReturn(new org.example.smartreview.module.system.dto.PageResult<>(2, List.of(parent, child)));
        when(dictService.createChildType(eq(9L), any())).thenReturn(child);
        when(dictService.updateType(eq(10L), any())).thenReturn(child);
        when(dictService.removeType(10L)).thenReturn(true);

        mockMvc.perform(get("/api/system/dicts/types")
                        .param("keyword", "business")
                        .param("pageNo", "1")
                        .param("pageSize", "10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[1].parentId").value("9"))
                .andExpect(jsonPath("$.data.records[1].dictCode").value("business_sub"));

        mockMvc.perform(post("/api/system/dicts/types/9/children")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dictCode":"business_sub","dictName":"业务子字典","status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.parentId").value("9"))
                .andExpect(jsonPath("$.data.dictName").value("业务子字典"));

        mockMvc.perform(put("/api/system/dicts/types/10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parentId":9,"dictCode":"business_sub","dictName":"业务子字典","status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.parentId").value("9"));

        mockMvc.perform(delete("/api/system/dicts/types/10")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void authenticatedUserCanManageDictionaryItemsAndReadItemsByTypeCode() throws Exception {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setRoleCode("admin");
        user.setStatus(1);
        when(userService.getUserByUsername("admin")).thenReturn(user);

        SysDictItem template = new SysDictItem();
        template.setId(21L);
        template.setDictTypeId(9L);
        template.setItemCode("system-layout");
        template.setItemName("系统布置图查询");
        template.setItemValue("查询某系统的布置图、流程图和相关专业图纸");
        template.setSortNo(10);
        template.setStatus(1);
        when(dictService.listItems(9L)).thenReturn(List.of(template));
        when(dictService.listItemsByTypeCode("prompt_kc")).thenReturn(List.of(template));
        when(dictService.createItem(any())).thenReturn(template);
        when(dictService.updateItem(eq(21L), any())).thenReturn(template);
        when(dictService.removeItem(21L)).thenReturn(true);

        mockMvc.perform(get("/api/system/dicts/items")
                        .param("dictTypeId", "9")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].itemCode").value("system-layout"))
                .andExpect(jsonPath("$.data[0].itemValue").value("查询某系统的布置图、流程图和相关专业图纸"));

        mockMvc.perform(get("/api/system/dicts/items/by-type/prompt_kc")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].itemName").value("系统布置图查询"));

        mockMvc.perform(post("/api/system/dicts/items")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dictTypeId":9,"itemCode":"system-layout","itemName":"系统布置图查询","itemValue":"查询某系统的布置图、流程图和相关专业图纸","sortNo":10,"status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemCode").value("system-layout"));

        mockMvc.perform(put("/api/system/dicts/items/21")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dictTypeId":9,"itemCode":"system-layout","itemName":"系统布置图查询","itemValue":"查询某系统的布置图、流程图和相关专业图纸","sortNo":10,"status":1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemValue").value("查询某系统的布置图、流程图和相关专业图纸"));

        mockMvc.perform(delete("/api/system/dicts/items/21")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    private String bearerToken() {
        return "Bearer " + jwtUtils.generateToken(1L, "admin");
    }
}
