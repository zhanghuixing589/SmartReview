package org.example.smartreview.module.file.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.example.smartreview.module.file.entity.FileResource;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件资源 Mapper
 */
/**
 * 中文注释：FileResourceMapper 属于文件资源管理模块，定义 MyBatis-Plus 数据访问入口，具体 SQL 优先放在 XML 映射文件中维护。
 */
@Mapper
public interface FileResourceMapper extends BaseMapper<FileResource> {
}
