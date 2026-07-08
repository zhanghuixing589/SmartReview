package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：SysUserRole 属于系统管理与权限模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {

    private Long id;
    private Long userId;
    private Long roleId;
    private OffsetDateTime createdAt;
}
