package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.AiRateLimit;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.TimeUnit;

/**
 * AI限流切面
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
@ConditionalOnProperty(name = "ai.enabled", havingValue = "true")
public class AiRateLimitAspect {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private static final String AI_LIMIT_KEY_PREFIX = "ai:limit:";
    
    @Around("@annotation(aiRateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 如果未登录，可能无法限流，或者抛出异常
            log.warn("AI 限流校验失败: 用户未登录");
            return joinPoint.proceed();
        }

        String today = LocalDate.now().toString();
        String key = AI_LIMIT_KEY_PREFIX + userId + ":" + today;

        String countStr = stringRedisTemplate.opsForValue().get(key);
        int count = countStr == null ? 0 : Integer.parseInt(countStr);

        if (count >= aiRateLimit.value()) {
            log.warn("用户 {} AI 调用次数超限: {}/{}", userId, count, aiRateLimit.value());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日 AI 调用次数已达上限 (" + aiRateLimit.value() + "次)，请明天再试");
        }

        Object result = joinPoint.proceed();

        // 成功后计数加 1
        Long newCount = stringRedisTemplate.opsForValue().increment(key);
        if (newCount != null && newCount == 1) {
            // 设置过期时间为 24 小时
            stringRedisTemplate.expire(key, 24, TimeUnit.HOURS);
        }
        
        log.debug("AI 限流计数更新: userId={}, count={}", userId, newCount);
        return result;
    }
}
