package com.souten.springbootbase.common;

import com.souten.springbootbase.common.enums.ResultCodeEnum;

public class CustomException extends RuntimeException {

    private String code;

    public CustomException(ResultCodeEnum resultCodeEnum) {
        super(resultCodeEnum.msg);
        this.code = resultCodeEnum.code;
    }

    public CustomException(String code, String msg) {
        super(msg);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
