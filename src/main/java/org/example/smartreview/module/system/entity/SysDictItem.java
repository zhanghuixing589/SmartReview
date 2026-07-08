package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 中文注释：SysDictItem 属于系统管理与权限模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。
 */
@Data
@TableName("sys_dict_item")
public class SysDictItem {

    private Long id;
    private Long dictTypeId;
    private String itemCode;
    private String itemName;
    private String itemValue;
    private Integer sortNo;
    private Integer status;
    private String remark;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
