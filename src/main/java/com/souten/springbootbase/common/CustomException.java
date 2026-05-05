package com.souten.springbootbase.common;

import com.souten.springbootbase.common.enums.ResultCodeEnum;

/**
 * 自定义业务异常
 */
public class CustomException extends RuntimeException {

    private Integer code;

    public CustomException(ResultCodeEnum resultCodeEnum) {
        super(resultCodeEnum.getDesc());
        this.code = resultCodeEnum.getCode();
    }

    public CustomException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }
}
