package io.github.fantasticname.campusailostandfound.common;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import io.github.fantasticname.campusailostandfound.context.TraceIdContext;
/**
 * 全局响应增强，统一注入 traceId
 *
 * @author FantasticName
 */
@ControllerAdvice
public class GlobalResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof Result<?> result) {
            // 如果响应体是 Result 类型，且 traceId 为空，则注入当前 traceId
            if (!StringUtils.hasText(result.getTraceId())) {
                result.setTraceId(TraceIdContext.get());
            }
            return result;
        }
        return body;
    }
}
