package org.example.smartreview.module.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识条目 Mapper
 */
@Mapper
public interface KnowledgeItemMapper extends BaseMapper<KnowledgeItem> {
}
