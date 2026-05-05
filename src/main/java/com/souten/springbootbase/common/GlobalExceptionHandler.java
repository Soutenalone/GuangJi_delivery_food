package com.souten.springbootbase.common;

import com.souten.springbootbase.common.enums.ResultCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 自定义业务异常
     */
    @ExceptionHandler(CustomException.class)
    public Result handleCustomException(CustomException e, jakarta.servlet.http.HttpServletResponse response) {
        log.error("业务异常: code={}, msg={}", e.getCode(), e.getMessage());
        response.setStatus(e.getCode());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验异常 (@Valid)
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result handleValidException(Exception e, jakarta.servlet.http.HttpServletResponse response) {
        String message = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException) {
            FieldError fieldError = ((MethodArgumentNotValidException) e).getBindingResult().getFieldError();
            if (fieldError != null) {
                message = fieldError.getDefaultMessage();
            }
        } else if (e instanceof BindException) {
            FieldError fieldError = ((BindException) e).getBindingResult().getFieldError();
            if (fieldError != null) {
                message = fieldError.getDefaultMessage();
            }
        }
        response.setStatus(ResultCodeEnum.PARAM_ERROR.getCode());
        return Result.error(ResultCodeEnum.PARAM_ERROR.getCode(), message);
    }

    /**
     * 其他未知异常
     */
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e, jakarta.servlet.http.HttpServletResponse response) {
        log.error("系统异常: ", e);
        response.setStatus(ResultCodeEnum.SYSTEM_ERROR.getCode());
        return Result.error(ResultCodeEnum.SYSTEM_ERROR);
    }
}
