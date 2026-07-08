package org.example.smartreview.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.system.dto.MenuRequest;
import org.example.smartreview.module.system.entity.SysMenu;
import org.example.smartreview.module.system.mapper.SysMenuMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 中文注释：SysMenuService 属于系统管理与权限模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。
 */
@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    public List<SysMenu> listMenus() {
        // 中文注释：按父级、排序号、ID 排序，保证前端构建菜单树时节点顺序稳定。
        return list(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getParentId)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
    }

    public SysMenu createMenu(MenuRequest request) {
        // 中文注释：创建菜单统一走 toMenu，是为了把 parentId=0 和空排序号这些前端输入归一化。
        SysMenu menu = toMenu(request);
        save(menu);
        return menu;
    }

    public SysMenu updateMenu(Long id, MenuRequest request) {
        // 中文注释：更新前先确认菜单存在，避免编辑不存在菜单时静默失败。
        SysMenu menu = getRequired(id);
        BeanUtils.copyProperties(request, menu);
        menu.setParentId(defaultParentId(menu.getParentId()));
        menu.setSortNo(defaultSortNo(menu.getSortNo()));
        updateById(menu);
        return menu;
    }

    private SysMenu getRequired(Long id) {
        // 中文注释：菜单不存在时统一抛 NOT_FOUND，让控制器保持薄层转发。
        SysMenu menu = getById(id);
        if (menu == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return menu;
    }

    private SysMenu toMenu(MenuRequest request) {
        // 中文注释：DTO 转实体集中处理默认值，避免创建和更新菜单使用不同规则。
        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(request, menu);
        menu.setParentId(defaultParentId(menu.getParentId()));
        menu.setSortNo(defaultSortNo(menu.getSortNo()));
        return menu;
    }

    private Long defaultParentId(Long parentId) {
        // 中文注释：前端可能用 0 表示根节点，入库时改为 null 以匹配数据库父子关系语义。
        return parentId == null || parentId == 0 ? null : parentId;
    }

    private Integer defaultSortNo(Integer sortNo) {
        // 中文注释：排序号默认 0，保证未填写排序号的菜单仍能稳定参与排序。
        return sortNo == null ? 0 : sortNo;
    }
}
