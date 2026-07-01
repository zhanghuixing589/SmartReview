package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_role")
public class SysRole {

    private Long id;
    private String roleCode;
    private String roleName;
    private Integer status;
    private OffsetDateTime createdAt;
}
