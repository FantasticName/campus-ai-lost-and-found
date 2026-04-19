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
// 只有配置文件中 ai.enabled=true 才生效，开发环境不要限流，现在我硬编码了true
public class AiRateLimitAspect {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private static final String AI_LIMIT_KEY_PREFIX = "ai:limit:";
    
    @Around("@annotation(aiRateLimit)")
    public Object checkRateLimit(ProceedingJoinPoint joinPoint, AiRateLimit aiRateLimit) throws Throwable {
        // 1. 获取当前是哪个用户
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 如果未登录，可能无法限流，或者抛出异常（不要怕，因为有登录鉴权的切面类，会拦截未登录的请求）
            log.warn("AI 限流校验失败: 用户未登录");
            return joinPoint.proceed();
        }


        // 2. 组装 Redis 的 Key: "ai:limit:1:2026-04-19"
        String today = LocalDate.now().toString();
        String key = AI_LIMIT_KEY_PREFIX + userId + ":" + today;

        // 3. 查 Redis，看今天已经调用了多少次
        String countStr = stringRedisTemplate.opsForValue().get(key);
        int count = countStr == null ? 0 : Integer.parseInt(countStr);

        // 4. 判断是否超额
        if (count >= aiRateLimit.value()) {
            // 超了！直接扔出异常，后面的代码（真正的 AI 业务）根本执行不到
            log.warn("用户 {} AI 调用次数超限: {}/{}", userId, count, aiRateLimit.value());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日 AI 调用次数已达上限 (" + aiRateLimit.value() + "次)，请明天再试");
        }

        // 5. 没超？那先放你过去执行业务逻辑（去调用 AI）
        Object result = joinPoint.proceed();

        // 成功后计数加 1
        Long newCount = stringRedisTemplate.opsForValue().increment(key);
        if (newCount != null && newCount == 1) {
            // 如果是今天第一次调用，设置这个 Key 24小时后自动过期（自动清零）
            stringRedisTemplate.expire(key, 24, TimeUnit.HOURS);
        }
        
        log.debug("AI 限流计数更新: userId={}, count={}", userId, newCount);
        return result;
    }
}
