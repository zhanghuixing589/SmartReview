package org.example.smartreview.module.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.smartreview.module.knowledge.entity.KnowledgeChunk;

/**
 * 中文注释：KnowledgeChunkMapper 属于知识库与文档解析模块，定义 MyBatis-Plus 数据访问入口，具体 SQL 优先放在 XML 映射文件中维护。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Mapper
public interface KnowledgeChunkMapper extends BaseMapper<KnowledgeChunk> {
}
