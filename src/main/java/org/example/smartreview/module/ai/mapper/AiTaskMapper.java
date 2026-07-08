package org.example.smartreview.module.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.smartreview.module.ai.entity.AiTask;

/**
 * 中文注释：AiTaskMapper 是 ai_task 表的 MyBatis-Plus 访问入口。
 * 当前业务只需要基础 insert/select/update，所以继承 BaseMapper 即可，不额外声明 SQL 方法。
 */
@Mapper
public interface AiTaskMapper extends BaseMapper<AiTask> {
}
