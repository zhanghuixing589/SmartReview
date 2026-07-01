package org.example.smartreview.module.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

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
