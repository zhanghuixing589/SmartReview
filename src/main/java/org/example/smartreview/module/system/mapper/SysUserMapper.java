package org.example.smartreview.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.smartreview.module.system.entity.SysUser;

/**
 * 中文注释：SysUserMapper 属于系统管理与权限模块，定义 MyBatis-Plus 数据访问入口，具体 SQL 优先放在 XML 映射文件中维护。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
