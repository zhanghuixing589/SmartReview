package org.example.smartreview.module.search.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.example.smartreview.common.mybatis.JsonbStringTypeHandler;

import java.time.OffsetDateTime;

/**
 * 中文注释：DrawingQaRecord 属于图纸智能快查与专业问答模块，映射数据库表字段，是服务层和 Mapper 之间传递持久化数据的核心模型。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Data
@TableName(value = "drawing_qa_record", autoResultMap = true)
public class DrawingQaRecord {

    private Long id;
    /** 中文注释：关联 ai_task，前端轮询任务状态时可回到同一条问答记录。 */
    private Long taskId;
    private Long knowledgeItemId;
    /** 中文注释：保存用户提交的专业问题原文，历史问答列表直接展示该字段。 */
    private String question;
    /** 中文注释：保存 DeepSeek 返回或降级后的回答正文。 */
    private String answer;
    /** 中文注释：只保存通过系统定位点校验后的坐标 JSON，避免信任模型臆造的位置。 */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String answerLocations;
    private String errorMessage;
    /** 中文注释：问答记录状态与 ai_task 状态保持同步，方便按记录维度筛选历史。 */
    private String status;
    private Long createdBy;
    private OffsetDateTime createdAt;
}
