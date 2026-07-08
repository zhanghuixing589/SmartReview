package org.example.smartreview.module.system.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 中文注释：PageResult 属于系统管理与权限模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {
    private long total;
    private List<T> records;
}
