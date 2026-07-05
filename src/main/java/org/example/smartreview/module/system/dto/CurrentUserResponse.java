package org.example.smartreview.module.system.dto;

import java.util.List;
import org.example.smartreview.module.system.entity.SysMenu;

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
