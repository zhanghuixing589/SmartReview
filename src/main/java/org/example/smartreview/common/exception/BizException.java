package org.example.smartreview.common.exception;

import lombok.Getter;
import org.example.smartreview.common.result.ResultCode;

/**
 * 中文注释：BizException 属于异常处理模块，封装业务异常和全局异常转换，保证接口错误结构一致。
 */
@Getter
public class BizException extends RuntimeException {
//    业务异常

    private Integer code;

    public BizException(String message) {

        super(message);

        this.code = ResultCode.ERROR.getCode();
    }

    public BizException(Integer code, String message) {

        super(message);

        this.code = code;
    }

    public BizException(ResultCode resultCode) {

        super(resultCode.getMessage());

        this.code = resultCode.getCode();
    }
}