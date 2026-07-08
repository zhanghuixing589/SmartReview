package org.example.smartreview.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.example.smartreview.common.result.Result;
import org.example.smartreview.common.result.ResultCode;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.validation.BindException;

import javax.validation.ConstraintViolationException;

/**
 * 中文注释：GlobalExceptionHandler 属于异常处理模块，封装业务异常和全局异常转换，保证接口错误结构一致。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
//    统一异常处理

    /*业务异常*/
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException e){
        log.warn("业务异常：{}",e.getMessage());

        return Result.fail(
                e.getCode(),
                e.getMessage()
        );
    }

    /*
    * @Valid参数校验异常
    * */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e){
        String message = e.getBindingResult()
                .getFieldError()
                .getDefaultMessage();

        return Result.fail(ResultCode.BAD_REQUEST.getCode(), message);
    }

    /*表单参数异常*/
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e){
        String message = e.getBindingResult()
                .getFieldError()
                .getDefaultMessage();

        return Result.fail(ResultCode.BAD_REQUEST.getCode(), message);
    }

    /*
    单参数校验异常
    * */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolationException(ConstraintViolationException e){
        return Result.fail(ResultCode.BAD_REQUEST.getCode(), e.getMessage());
    }

    /*未知异常*/
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        return Result.fail(ResultCode.BAD_REQUEST.getCode(), ResultCode.BAD_REQUEST.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e){
        log.error("系统异常",e);
        return Result.fail(ResultCode.ERROR.getCode(), ResultCode.ERROR.getMessage());
    }

}
