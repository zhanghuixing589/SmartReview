package org.example.smartreview.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 中文注释：ResultCode 属于统一响应模块，封装统一响应码和响应体，减少控制层重复拼装返回值。
 */
@Getter
@AllArgsConstructor
public enum ResultCode {
    SUCCESS(200,"操作成功"),
    BAD_REQUEST(400,"请求参数错误"),
    UNAUTHORIZED(401,"未登录"),
    FORBIDDEN(403,"无权限访问"),
    NOT_FOUND(404,"资源不存在"),
    FILE_NOT_FOUND(1001,"文件不存在"),
    FILE_UPLOAD_FAILED(1002,"文件上传失败"),
    FILE_PARSE_FAILED(1003,"文件解析失败"),
    KNOWLEDGE_NOT_FOUND(2001,"知识条目不存在"),
    SEARCH_FAILED(3001,"检索失败"),
    AI_CALL_FAILED(4001,"AI服务调用失败"),
    REVIEW_FAILED(5001,"文件审查失败"),
    ERROR(500,"系统异常");

    private final Integer code;
    private final String message;
}
