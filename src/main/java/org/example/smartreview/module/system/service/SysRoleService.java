package org.example.smartreview.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.RoleRequest;
import org.example.smartreview.module.system.entity.SysRole;
import org.example.smartreview.module.system.entity.SysRoleMenu;
import org.example.smartreview.module.system.mapper.SysRoleMenuMapper;
import org.example.smartreview.module.system.mapper.SysRoleMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 中文注释：SysRoleService 属于系统管理与权限模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。
 */
@Service
@RequiredArgsConstructor
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {
//ID的生成依赖mp的全局策略 -》雪花算法生成id

    private final SysRoleMenuMapper roleMenuMapper;

    public PageResult<SysRole> pageRoles(String keyword, long pageNo, long pageSize) {
        // 中文注释：角色编码和角色名称都支持模糊搜索，方便管理员按技术标识或中文名称定位角色。
        var query = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(keyword), SysRole::getRoleCode, keyword)
                .or(StringUtils.hasText(keyword), wrapper -> wrapper.like(SysRole::getRoleName, keyword))
                .orderByDesc(SysRole::getCreatedAt);
        Page<SysRole> page = page(new Page<>(pageNo, pageSize), query);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysRole createRole(RoleRequest request) {
        // 中文注释：创建角色统一走 toRole，是为了集中处理默认启用状态。
        SysRole role = toRole(request);
        save(role);
        return role;
    }

    public SysRole updateRole(Long id, RoleRequest request) {
        // 中文注释：更新前先确认角色存在，避免 MyBatis-Plus 静默更新 0 行让前端误以为成功。
        SysRole role = getRequired(id);
        BeanUtils.copyProperties(request, role);
        role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        updateById(role);
        return role;
    }

    public SysRole updateStatus(Long id, Integer status) {
        // 中文注释：状态单独更新用于列表页快速启停角色，不要求前端提交完整角色表单。
        SysRole role = getRequired(id);
        role.setStatus(status == null ? 1 : status);
        updateById(role);
        return role;
    }

    public List<Long> listRoleMenuIds(Long roleId) {
        // 中文注释：读取角色菜单前先校验角色存在，避免返回一个不存在角色的空菜单列表造成误判。
        getRequired(roleId);
        return roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream()
                .map(SysRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Transactional
    public boolean assignRoleMenus(Long roleId, List<Long> menuIds) {
        // 中文注释：分配菜单必须放在事务里，因为先删旧关系再插新关系，中途失败会造成权限丢失。
        getRequired(roleId);
        // 中文注释：先删除旧关系再写入新关系，比逐条比对增删更简单，也能准确表达“本次提交就是最终权限集合”。
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null || menuIds.isEmpty()) {
            // 中文注释：空菜单列表表示清空该角色权限，因此删除旧关系后可以直接返回。
            return true;
        }
        menuIds.stream()
                // 中文注释：过滤空值和去重，避免前端重复提交导致关系表出现无效或重复数据。
                .filter(Objects::nonNull)
                .distinct()
                .forEach(menuId -> {
                    SysRoleMenu roleMenu = new SysRoleMenu();
                    roleMenu.setRoleId(roleId);
                    roleMenu.setMenuId(menuId);
                    roleMenuMapper.insert(roleMenu);
                });
        return true;
    }

    private SysRole getRequired(Long id) {
        // 中文注释：角色相关写操作统一校验存在性，保证控制器无需重复处理 NOT_FOUND。
        SysRole role = getById(id);
        if (role == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return role;
    }

    private SysRole toRole(RoleRequest request) {
        // 中文注释：DTO 转实体集中在这里，避免创建和更新对默认状态的处理不一致。
        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);
        role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return role;
    }
}
