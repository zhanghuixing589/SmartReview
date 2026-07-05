package org.example.smartreview.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.common.utils.JwtUtils;
import org.example.smartreview.module.system.dto.CurrentUserResponse;
import org.example.smartreview.module.system.dto.LoginRequest;
import org.example.smartreview.module.system.dto.LoginResponse;
import org.example.smartreview.module.system.dto.PageResult;
import org.example.smartreview.module.system.dto.UserRequest;
import org.example.smartreview.module.system.entity.SysMenu;
import org.example.smartreview.module.system.entity.SysRole;
import org.example.smartreview.module.system.entity.SysRoleMenu;
import org.example.smartreview.module.system.entity.SysUserRole;
import org.example.smartreview.module.system.mapper.SysMenuMapper;
import org.example.smartreview.module.system.mapper.SysRoleMapper;
import org.example.smartreview.module.system.mapper.SysRoleMenuMapper;
import org.example.smartreview.module.system.entity.SysUser;
import org.example.smartreview.module.system.mapper.SysUserMapper;
import org.example.smartreview.module.system.mapper.SysUserRoleMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> {

    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysUserRoleMapper userRoleMapper;

    public LoginResponse login(LoginRequest request) {
        SysUser user = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername()), false);
        if (user == null || !StringUtils.hasText(user.getPassword())
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.UNAUTHORIZED.getCode(), "invalid username or password");
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "user is disabled");
        }
        return new LoginResponse(
                jwtUtils.generateToken(user.getId(), user.getUsername()),
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getRoleCode()
        );
    }

    public SysUser register(UserRequest request) {
        if (existsByUsername(request.getUsername(), null)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        SysUser user = toUser(request);
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "password is required");
        }
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        // 注册用户默认角色为 user
        if (!StringUtils.hasText(user.getRoleCode())) {
            user.setRoleCode("business_user");
        }
        save(user);
        user.setPassword(null);
        return user;
    }

    /**
     * 根据用户名获取用户
     */
    public SysUser getUserByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username), false);
    }

    public CurrentUserResponse getCurrentUserProfile(String username) {
        SysUser user = getUserByUsername(username);
        if (user == null) {
            return null;
        }
        SysRole role = findActiveRole(user.getRoleCode());
        List<SysMenu> menus = role == null ? List.of() : menusByRole(role.getId());
        List<String> permissionCodes = menus.stream()
                .map(SysMenu::getPermissionCode)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        return new CurrentUserResponse(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getRoleCode(),
                role == null ? null : role.getRoleName(),
                menus,
                permissionCodes
        );
    }


    public PageResult<SysUser> pageUsers(String keyword, long pageNo, long pageSize) {
        var query = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(keyword), SysUser::getUsername, keyword)
                .or(StringUtils.hasText(keyword), wrapper -> wrapper.like(SysUser::getRealName, keyword))
                .orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> page = page(new Page<>(pageNo, pageSize), query);
        page.getRecords().forEach(user -> user.setPassword(null));
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysUser createUser(UserRequest request) {
        if (existsByUsername(request.getUsername(), null)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        SysUser user = toUser(request);
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        save(user);
        String roleCode = request.getRoleCode();
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .eq(SysRole::getStatus, 1)
                .last("limit 1"));
        if ( role == null){
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "role not found or inactive");
        }

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);

        user.setPassword(null);
        return user;
    }

    public SysUser updateUser(Long id, UserRequest request) {
        SysUser user = getRequired(id);
        if (existsByUsername(request.getUsername(), id)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        user.setUsername(request.getUsername());
        user.setRealName(request.getRealName());
        user.setRoleCode(request.getRoleCode());
        user.setStatus(defaultStatus(request.getStatus()));
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        updateById(user);
        user.setPassword(null);
        return user;
    }

    public SysUser updateStatus(Long id, Integer status) {
        SysUser user = getRequired(id);
        user.setStatus(defaultStatus(status));
        updateById(user);
        user.setPassword(null);
        return user;
    }

    @Transactional
    public boolean deleteUser(Long id) {
        getRequired(id);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, id));
        try {
            return removeById(id);
        } catch (DataIntegrityViolationException e) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "用户存在业务数据引用，不能直接删除，请停用该用户");
        }
    }

    public SysUser getSafeById(Long id) {
        SysUser user = getRequired(id);
        user.setPassword(null);
        return user;
    }

    private SysUser getRequired(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return user;
    }

    private boolean existsByUsername(String username, Long excludedId) {
        if (!StringUtils.hasText(username)) {
            return false;
        }
        var query = new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username);
        if (excludedId != null) {
            query.ne(SysUser::getId, excludedId);
        }
        return count(query) > 0;
    }

    private SysUser toUser(UserRequest request) {
        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setStatus(defaultStatus(request.getStatus()));
        return user;
    }

    private SysRole findActiveRole(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return null;
        }
        return roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .eq(SysRole::getStatus, 1)
                .last("limit 1"));
    }

    private List<SysMenu> menusByRole(Long roleId) {
        List<Long> menuIds = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream()
                .map(SysRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .toList();
        if (menuIds.isEmpty()) {
            return List.of();
        }
        return menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .in(SysMenu::getId, menuIds)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
    }

    private Integer defaultStatus(Integer status) {
        return status == null ? 1 : status;
    }


}
