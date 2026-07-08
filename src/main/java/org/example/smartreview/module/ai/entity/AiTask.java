package org.example.smartreview.module.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;
import lombok.Data;

/**
 * 中文注释：AiTask 映射 ai_task 表，用来记录图纸快查和专业问答这类 AI 相关任务的生命周期。
 * 之所以独立成表，是为了让前端能按 taskId 轮询，也让后端能保留输入、状态、耗时和错误摘要。
 */
@Data
@TableName("ai_task")
public class AiTask {

    /** 中文注释：数据库主键由持久层维护，业务代码只用它关联 search_result、drawing_qa_record 等结果表。 */
    private Long id;
    /** 中文注释：任务编号面向日志和排查，避免把递增主键当作外部可读编号。 */
    private String taskNo;
    /** 中文注释：任务类型区分 drawing_search、drawing_professional_qa 等业务场景，后续查询和统计都依赖它。 */
    private String taskType;
    /** 中文注释：用户 ID 用来隔离任务归属，避免一个用户查到另一个用户的 AI 任务。 */
    private Long userId;
    /** 中文注释：保存用户输入原文，原因是历史记录引用和问题复现都需要看到当时问了什么。 */
    private String inputText;
    /** 中文注释：任务状态用于前端展示 processing/success/failed，也用于后台区分成功和失败流程。 */
    private String status;
    /** 中文注释：进度字段给异步任务轮询使用，当前专业问答只使用 0 和 100 两个阶段。 */
    private Integer progress;
    /** 中文注释：取消标记是预留控制位，避免以后支持取消任务时改表结构。 */
    private Boolean cancelFlag;
    /** 中文注释：回调地址是预留异步通知能力，当前业务还没有启用。 */
    private String callbackUrl;
    /** 中文注释：模型服务商单独记录，方便以后区分 deepseek、openai 或本地模型。 */
    private String modelProvider;
    /** 中文注释：模型名称单独记录，方便排查某次回答是由哪个模型版本生成的。 */
    private String modelName;
    /** 中文注释：提示词版本用于以后做效果回放和版本对比，当前业务暂未强制填写。 */
    private String promptVersion;
    /** 中文注释：重试次数用于异步任务重试策略，当前流程暂时不自动重试。 */
    private Integer retryCount;
    /** 中文注释：token 用量用于成本统计，当前 DeepSeekClient 还没有从响应中回填该值。 */
    private Integer tokenUsage;
    /** 中文注释：开始时间用于计算耗时，也用于按时间筛选任务。 */
    private OffsetDateTime startTime;
    /** 中文注释：结束时间用于标记任务进入终态，前端可据此判断轮询是否可以停止。 */
    private OffsetDateTime endTime;
    /** 中文注释：耗时毫秒数避免每次展示都重新计算 startTime 和 endTime。 */
    private Long durationMs;
    /** 中文注释：错误信息保存归一化摘要，不保存第三方模型原始敏感响应。 */
    private String errorMessage;
    /** 中文注释：创建时间由数据库记录，用来按时间倒序展示任务历史。 */
    private OffsetDateTime createdAt;
}
