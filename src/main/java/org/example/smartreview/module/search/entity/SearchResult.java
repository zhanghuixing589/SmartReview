package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 中文注释：SearchResult 属于图纸智能快查与专业问答模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Data
@TableName("search_result")
public class SearchResult {

    private Long id;
    private Long taskId;
    private Long knowledgeItemId;
    private BigDecimal relevanceScore;
    private Integer rankNo;
    private OffsetDateTime createdAt;
}
