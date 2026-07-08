package org.example.smartreview.common.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 中文注释：Result 属于统一响应模块，封装统一响应码和响应体，减少控制层重复拼装返回值。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Result<T> {
    private Integer code;
    private String message;
    private T data;
    public static <T> Result<T> success(T data){
        return new Result<>(200,"success",data);
    }

    public static <T> Result<T> fail (Integer code,String message){
        return new Result<>(code,message,null);
    }
}
