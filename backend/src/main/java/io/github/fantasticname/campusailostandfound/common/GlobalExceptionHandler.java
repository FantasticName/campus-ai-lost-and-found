package io.github.fantasticname.campusailostandfound.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import io.github.fantasticname.campusailostandfound.context.TraceIdContext;
import java.util.stream.Collectors;
/**
 * 全局异常统一处理
 * 
 * @author FantasticName
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理 @Valid 参数校验失败异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException ex) {
        // 收集所有字段错误，拼接为友好提示
        String errorMsg = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        
        log.warn("参数校验失败: {}", errorMsg);
        Result<?> result = Result.error(ErrorCode.PARAMS_ERROR, errorMsg);
        result.setTraceId(TraceIdContext.get());
        return result;
    }

    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, msg={}", e.getCode(), e.getMessage());
        Result<?> result = Result.error(e.getCode(), e.getMessage());
        result.setTraceId(TraceIdContext.get());
        return result;
    }

    /**
     * 处理系统未知异常（兜底）
     */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("系统未知异常: ", e);
        Result<?> result = Result.error(ErrorCode.SYSTEM_ERROR, "系统繁忙，请稍后重试");
        result.setTraceId(TraceIdContext.get());
        return result;
    }
}
