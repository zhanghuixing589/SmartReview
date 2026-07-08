package org.example.smartreview.module.system.dto;

import java.util.List;
import org.example.smartreview.module.system.entity.SysMenu;

/**
 * 中文注释：CurrentUserResponse 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
public record CurrentUserResponse(
        Long userId,
        String username,
        String realName,
        String roleCode,
        String roleName,
        List<SysMenu> menus,
        List<String> permissionCodes
) {
}
