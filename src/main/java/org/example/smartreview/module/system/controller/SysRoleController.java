package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.RoleMenuAssignRequest;
import org.example.smartreview.module.system.dto.RoleRequest;
import org.example.smartreview.module.system.entity.SysRole;
import org.example.smartreview.module.system.service.SysRoleService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中文注释：SysRoleController 属于系统管理与权限模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。
 */
@RestController
@RequestMapping("/api/system/roles")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService roleService;

    @GetMapping
    public Result<PageResult<SysRole>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        // 中文注释：角色列表需要同时支持关键字检索和分页，所以 Controller 只收集查询条件，具体组合条件交给 Service 统一处理。
        return Result.success(roleService.pageRoles(keyword, pageNo, pageSize));
    }

    @PostMapping
    public Result<SysRole> create(@Valid @RequestBody RoleRequest request) {
        // 中文注释：新增角色必须走 Service，是为了把角色编码唯一性、默认状态和字段落库规则集中在一处校验。
        return Result.success(roleService.createRole(request));
    }

    @PutMapping("/{id}")
    public Result<SysRole> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        // 中文注释：路径上的 id 表示要修改的角色，方法体只传入业务字段，避免前端伪造实体主键覆盖其他角色。
        return Result.success(roleService.updateRole(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<SysRole> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        // 中文注释：状态变更是独立高频操作，单独接口可以避免前端为启停角色提交整份角色表单。
        return Result.success(roleService.updateStatus(id, status));
    }

    @GetMapping("/{id}/menus")
    public Result<List<Long>> listMenus(@PathVariable Long id) {
        // 中文注释：权限编辑页只需要菜单 id 集合做勾选回显，不返回完整菜单树可以减少接口负担。
        return Result.success(roleService.listRoleMenuIds(id));
    }

    @PutMapping("/{id}/menus")
    public Result<Boolean> assignMenus(@PathVariable Long id, @RequestBody RoleMenuAssignRequest request) {
        // 中文注释：角色授权会重建 role-menu 关联，所以统一交给事务型 Service，保证删除旧权限和写入新权限同时成功或失败。
        return Result.success(roleService.assignRoleMenus(id, request.getMenuIds()));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        // 中文注释：角色删除目前复用 MyBatis-Plus 的主键删除，Controller 保持薄层，只负责暴露资源删除语义。
        return Result.success(roleService.removeById(id));
    }
}
