package io.github.fantasticname.campusailostandfound.aspect;

import com.alibaba.fastjson2.JSON;
import io.github.fantasticname.campusailostandfound.context.TraceIdContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 日志切面
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
public class LogAspect {

    @Pointcut("execution(* io.github.fantasticname.campusailostandfound.controller..*.*(..))")
    public void controllerPointcut() {}

    @Around("controllerPointcut()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        
        // 1. 获取请求详情
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes.getRequest();
        
        String url = request.getRequestURL().toString();
        String method = request.getMethod();
        String ip = request.getRemoteAddr();
        String className = joinPoint.getTarget().getClass().getName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        // 2. 打印请求日志（包括处理无法序列化的对象）
        Object[] logArgs = sanitizeArgs(args);
        log.info("Request: [{} {}] [IP: {}] [Method: {}.{}] [Args: {}]", 
                method, url, ip, className, methodName, JSON.toJSONString(logArgs));

        Object result = null;
        try {
            // 3. 执行目标方法
            result = joinPoint.proceed();
            return result;
        } finally {
            // 4. 打印响应日志和耗时
            long end = System.currentTimeMillis();
            log.info("Response: [{} {}] [Cost: {}ms] [Result: {}]", 
                    method, url, (end - start), JSON.toJSONString(result));
        }
    }

    /**
     * 清理参数中的 MultipartFile、HttpServletRequest、HttpServletResponse 等对象
     */
    private Object[] sanitizeArgs(Object[] args) {
        if (args == null) {
            return new Object[0];
        }
        List<Object> sanitized = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg instanceof MultipartFile file) {
                Map<String, Object> map = new HashMap<>();
                map.put("fileName", file.getOriginalFilename());
                map.put("size", file.getSize());
                map.put("contentType", file.getContentType());
                sanitized.add(map);
            } else if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                sanitized.add(arg.getClass().getSimpleName());
            } else {
                sanitized.add(arg);
            }
        }
        return sanitized.toArray();
    }
}
