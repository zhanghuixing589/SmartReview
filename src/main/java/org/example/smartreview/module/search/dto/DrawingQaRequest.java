package org.example.smartreview.module.search.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 中文注释：DrawingQaRequest 属于图纸智能快查与专业问答模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
public class DrawingQaRequest {

    @NotBlank
    @Size(max = 2000)
    private String question;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}
