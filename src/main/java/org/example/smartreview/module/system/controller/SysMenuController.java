package org.example.smartreview.module.system.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.module.system.dto.MenuRequest;
import org.example.smartreview.module.system.entity.SysMenu;
import org.example.smartreview.module.system.service.SysMenuService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中文注释：SysMenuController 属于系统管理与权限模块，对外暴露 HTTP 接口，负责参数接收、登录态读取和服务层调用编排。
 */
@RestController
@RequestMapping("/api/system/menus")
@RequiredArgsConstructor
public class SysMenuController {

    private final SysMenuService menuService;

    @GetMapping
    public Result<List<SysMenu>> list() {
        // 中文注释：菜单通常用于前端路由和权限树，返回已排序列表即可由前端按 parentId 组装展示。
        return Result.success(menuService.listMenus());
    }

    @PostMapping
    public Result<SysMenu> create(@Valid @RequestBody MenuRequest request) {
        // 中文注释：新增菜单要补默认父级、排序和状态，因此 Controller 只接收表单，交给 Service 生成可落库实体。
        return Result.success(menuService.createMenu(request));
    }

    @PutMapping("/{id}")
    public Result<SysMenu> update(@PathVariable Long id, @Valid @RequestBody MenuRequest request) {
        // 中文注释：更新菜单时以路径 id 为准，避免请求体中的字段影响主键定位。
        return Result.success(menuService.updateMenu(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        // 中文注释：删除菜单是标准资源删除动作，这里直接委托 Service/Mapper，保持接口层不掺杂数据库细节。
        return Result.success(menuService.removeById(id));
    }
}
