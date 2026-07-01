package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_role_menu")
public class SysRoleMenu {

    private Long id;
    private Long roleId;
    private Long menuId;
    private OffsetDateTime createdAt;
}
