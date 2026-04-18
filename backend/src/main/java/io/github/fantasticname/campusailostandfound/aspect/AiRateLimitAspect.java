package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.AiRateLimit;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * AI限流切面 (骨架)
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
@ConditionalOnProperty(name = "ai.enabled", havingValue = "true")
public class AiRateLimitAspect {
    
    @Around("@annotation(aiRateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
        log.debug("AI 限流校验开始: limit={}", aiRateLimit.value());
        // TODO: 从Redis获取用户今日调用次数，超限抛异常
        
        Object result = joinPoint.proceed();
        
        log.debug("AI 限流校验通过");
        return result;
    }
}
