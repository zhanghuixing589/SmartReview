package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_menu")
public class SysMenu {

    private Long id;
    private Long parentId;
    private String menuCode;
    private String menuName;
    private String permissionCode;
    private Integer sortNo;
    private OffsetDateTime createdAt;
}
