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

/**
 * 中文注释：SysUserService 属于系统管理与权限模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。
 */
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
        // 中文注释：登录必须先按用户名查用户，因为密码哈希只保存在用户表里，不能直接用明文密码查询。
        SysUser user = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername()), false);
        // 中文注释：把用户不存在、未设置密码、密码不匹配统一成未授权，避免暴露账号是否存在。
        if (user == null || !StringUtils.hasText(user.getPassword())
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.UNAUTHORIZED.getCode(), "invalid username or password");
        }
        // 中文注释：禁用用户即使密码正确也不能拿到 token，保证后台停用立即生效。
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new BizException(ResultCode.FORBIDDEN.getCode(), "user is disabled");
        }
        // 中文注释：登录成功才生成 JWT，前端后续请求依赖 token 进入安全过滤链。
        return new LoginResponse(
                jwtUtils.generateToken(user.getId(), user.getUsername()),
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getRoleCode()
        );
    }

    public SysUser register(UserRequest request) {
        // 中文注释：用户名必须唯一，否则 JWT 和权限查询都会无法明确绑定到单个用户。
        if (existsByUsername(request.getUsername(), null)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        SysUser user = toUser(request);
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "password is required");
        }
        // 中文注释：密码只保存 BCrypt 哈希，原因是数据库泄露时不能暴露用户明文密码。
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        // 注册用户默认角色为 user
        if (!StringUtils.hasText(user.getRoleCode())) {
            user.setRoleCode("business_user");
        }
        save(user);
        // 中文注释：返回给前端前清空密码哈希，避免接口响应泄露敏感凭据。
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
        // 中文注释：当前用户资料必须从登录态用户名反查，避免前端自行传 userId 冒充其他用户。
        SysUser user = getUserByUsername(username);
        if (user == null) {
            return null;
        }
        // 中文注释：角色只取启用状态，禁用角色不再下发菜单和权限码。
        SysRole role = findActiveRole(user.getRoleCode());
        // 中文注释：菜单由角色关联关系推导，保证前端导航和后端权限配置同源。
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
        // 中文注释：用户名和真实姓名都参与模糊搜索，方便管理员按账号或姓名定位用户。
        var query = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(keyword), SysUser::getUsername, keyword)
                .or(StringUtils.hasText(keyword), wrapper -> wrapper.like(SysUser::getRealName, keyword))
                .orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> page = page(new Page<>(pageNo, pageSize), query);
        // 中文注释：分页结果同样清空密码哈希，因为列表接口会批量暴露更多用户数据。
        page.getRecords().forEach(user -> user.setPassword(null));
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    public SysUser createUser(UserRequest request) {
        // 中文注释：后台创建用户也要复用唯一性校验，避免和注册流程规则不一致。
        if (existsByUsername(request.getUsername(), null)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        SysUser user = toUser(request);
        if (StringUtils.hasText(request.getPassword())) {
            // 中文注释：后台创建时如果传了密码，也必须加密保存，不能因为是管理员操作就存明文。
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        save(user);
        String roleCode = request.getRoleCode();
        // 中文注释：创建用户后立即绑定启用角色，保证角色码和用户角色关联表保持一致。
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .eq(SysRole::getStatus, 1)
                .last("limit 1"));
        if ( role == null){
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "role not found or inactive");
        }

        // 中文注释：sys_user_role 是权限查询的关系表，单独插入是为了支持后续多角色扩展。
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);

        user.setPassword(null);
        return user;
    }

    public SysUser updateUser(Long id, UserRequest request) {
        SysUser user = getRequired(id);
        // 中文注释：修改用户名时排除当前用户自身，避免原用户名被误判为重复。
        if (existsByUsername(request.getUsername(), id)) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "username already exists");
        }
        user.setUsername(request.getUsername());
        user.setRealName(request.getRealName());
        user.setRoleCode(request.getRoleCode());
        user.setStatus(defaultStatus(request.getStatus()));
        if (StringUtils.hasText(request.getPassword())) {
            // 中文注释：只有传入新密码时才重置密码，避免编辑基本信息时把原密码清空。
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        updateById(user);
        user.setPassword(null);
        return user;
    }

    public SysUser updateStatus(Long id, Integer status) {
        SysUser user = getRequired(id);
        // 中文注释：状态单独更新是为了支持列表页快速启停用户，不要求前端提交完整用户表单。
        user.setStatus(defaultStatus(status));
        updateById(user);
        user.setPassword(null);
        return user;
    }

    @Transactional
    public boolean deleteUser(Long id) {
        getRequired(id);
        // 中文注释：删除用户前先删用户角色关系，避免关系表残留孤儿记录。
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, id));
        try {
            return removeById(id);
        } catch (DataIntegrityViolationException e) {
            // 中文注释：如果用户已被业务数据引用，就禁止硬删除，要求改为停用以保留审计链路。
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "用户存在业务数据引用，不能直接删除，请停用该用户");
        }
    }

    public SysUser getSafeById(Long id) {
        SysUser user = getRequired(id);
        user.setPassword(null);
        return user;
    }

    private SysUser getRequired(Long id) {
        // 中文注释：服务层统一做存在性校验，避免各个控制器重复判断空值。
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
        // 中文注释：excludedId 用于更新场景，让当前记录保留自己的用户名。
        var query = new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username);
        if (excludedId != null) {
            query.ne(SysUser::getId, excludedId);
        }
        return count(query) > 0;
    }

    private SysUser toUser(UserRequest request) {
        // 中文注释：DTO 转实体集中在这里，避免 create/register/update 三处重复默认值逻辑。
        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setStatus(defaultStatus(request.getStatus()));
        return user;
    }

    private SysRole findActiveRole(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return null;
        }
        // 中文注释：只返回启用角色，防止禁用角色继续给用户下发菜单和权限。
        return roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .eq(SysRole::getStatus, 1)
                .last("limit 1"));
    }

    private List<SysMenu> menusByRole(Long roleId) {
        // 中文注释：先查角色菜单关系表，再查菜单表，是因为角色和菜单是多对多关系。
        List<Long> menuIds = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream()
                .map(SysRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .toList();
        if (menuIds.isEmpty()) {
            return List.of();
        }
        // 中文注释：按 sortNo 和 id 排序，保证前端菜单展示稳定，不随数据库返回顺序波动。
        return menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .in(SysMenu::getId, menuIds)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
    }

    private Integer defaultStatus(Integer status) {
        // 中文注释：状态默认启用，减少创建表单必填项，同时保持历史接口兼容。
        return status == null ? 1 : status;
    }


}
