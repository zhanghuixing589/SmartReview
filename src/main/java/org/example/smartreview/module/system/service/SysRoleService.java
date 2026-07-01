package org.example.smartreview.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.RoleRequest;
import org.example.smartreview.module.system.entity.SysRole;
import org.example.smartreview.module.system.mapper.SysRoleMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {
//ID的生成依赖mp的全局策略 -》雪花算法生成id

    public PageResult<SysRole> pageRoles(String keyword, long pageNo, long pageSize) {
        var query = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(keyword), SysRole::getRoleCode, keyword)
                .or(StringUtils.hasText(keyword), wrapper -> wrapper.like(SysRole::getRoleName, keyword))
                .orderByDesc(SysRole::getCreatedAt);
        Page<SysRole> page = page(new Page<>(pageNo, pageSize), query);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysRole createRole(RoleRequest request) {
        SysRole role = toRole(request);
        save(role);
        return role;
    }

    public SysRole updateRole(Long id, RoleRequest request) {
        SysRole role = getRequired(id);
        BeanUtils.copyProperties(request, role);
        role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        updateById(role);
        return role;
    }

    public SysRole updateStatus(Long id, Integer status) {
        SysRole role = getRequired(id);
        role.setStatus(status == null ? 1 : status);
        updateById(role);
        return role;
    }

    private SysRole getRequired(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return role;
    }

    private SysRole toRole(RoleRequest request) {
        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);
        role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        return role;
    }
}
