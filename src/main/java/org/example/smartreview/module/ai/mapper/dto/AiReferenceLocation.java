package org.example.smartreview.module.ai.mapper.dto;

/**
 * 中文注释：AiReferenceLocation 表示模型建议引用的图纸定位点。
 * 这里不直接使用 search 模块的 DTO，是为了让 DeepSeekClient 不反向依赖具体业务模块。
 */
public record AiReferenceLocation(
        /** 中文注释：label 给前端或日志展示定位名称，不参与坐标可信匹配。 */
        String label,
        /** 中文注释：pageNo 标明 PDF 页码，业务层会用它和系统已有定位点做匹配。 */
        Integer pageNo,
        /** 中文注释：x 使用字符串保留模型/数据库坐标原貌，避免浮点转换造成匹配误差。 */
        String x,
        /** 中文注释：y 使用字符串保留坐标原貌，原因同 x 字段。 */
        String y,
        /** 中文注释：width 使用字符串是为了和数据库 JSONB 里的定位矩形稳定比较。 */
        String width,
        /** 中文注释：height 使用字符串是为了和数据库 JSONB 里的定位矩形稳定比较。 */
        String height,
        /** 中文注释：locateText 记录定位附近文本，方便前端展示引用依据。 */
        String locateText
) {
}
