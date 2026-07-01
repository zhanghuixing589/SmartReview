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

@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    public List<SysMenu> listMenus() {
        return list(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getParentId)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
    }

    public SysMenu createMenu(MenuRequest request) {
        SysMenu menu = toMenu(request);
        save(menu);
        return menu;
    }

    public SysMenu updateMenu(Long id, MenuRequest request) {
        SysMenu menu = getRequired(id);
        BeanUtils.copyProperties(request, menu);
        menu.setParentId(defaultParentId(menu.getParentId()));
        menu.setSortNo(defaultSortNo(menu.getSortNo()));
        updateById(menu);
        return menu;
    }

    private SysMenu getRequired(Long id) {
        SysMenu menu = getById(id);
        if (menu == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return menu;
    }

    private SysMenu toMenu(MenuRequest request) {
        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(request, menu);
        menu.setParentId(defaultParentId(menu.getParentId()));
        menu.setSortNo(defaultSortNo(menu.getSortNo()));
        return menu;
    }

    private Long defaultParentId(Long parentId) {
        return parentId == null || parentId == 0 ? null : parentId;
    }

    private Integer defaultSortNo(Integer sortNo) {
        return sortNo == null ? 0 : sortNo;
    }
}
