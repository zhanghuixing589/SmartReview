package org.example.smartreview.module.search.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.smartreview.module.search.entity.DrawingQaRecord;

/**
 * 中文注释：DrawingQaRecordMapper 属于图纸智能快查与专业问答模块，定义 MyBatis-Plus 数据访问入口，具体 SQL 优先放在 XML 映射文件中维护。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Mapper
public interface DrawingQaRecordMapper extends BaseMapper<DrawingQaRecord> {
}
