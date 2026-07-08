package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：SysDictType 属于系统管理与权限模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("sys_dict_type")
public class SysDictType {

    private Long id;
    private Long parentId;
    private String dictCode;
    private String dictName;
    private Integer status;
    private String remark;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
