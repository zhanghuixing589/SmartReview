package org.example.smartreview.module.search.dto;

import java.time.LocalDate;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 中文注释：SearchHistoryQuery 属于图纸智能快查与专业问答模块，定义接口请求或响应的数据结构，避免控制层直接暴露数据库实体。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Data
public class SearchHistoryQuery {

    private String keyword;
    private String period;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}
