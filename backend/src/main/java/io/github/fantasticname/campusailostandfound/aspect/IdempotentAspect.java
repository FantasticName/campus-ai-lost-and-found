package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.Idempotent;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 幂等性校验切面 (Token机制)
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
public class IdempotentAspect {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserService userService;

    private static final String SUBMIT_TOKEN_PREFIX = "submit_token:";

    @Around("@annotation(idempotent)")
    public Object doCheck(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        
        // 1. 获取请求头中的Token
        String token = request.getHeader("X-Submit-Token");
        log.debug("幂等性校验开始: businessType={}, token={}", idempotent.value(), token);

        if (StringUtils.isBlank(token)) {
            log.warn("幂等性校验失败: 缺少提交凭证 X-Submit-Token");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "缺少提交凭证");
        }

        // 2. 构建 Redis Key (从 UserContext 获取用户)
        Long userId = UserContext.getUserId();
        if (userId == null) {
            // 如果上下文没有用户，尝试从请求中获取（兜底）
            User loginUser = userService.getLoginUser(request);
            userId = loginUser.getId();
        }
        
        String businessType = idempotent.value();
        String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;

        // 3. 尝试删除
        Boolean deleted = redisTemplate.delete(key);
        if (Boolean.FALSE.equals(deleted)) {
            log.warn("幂等性校验失败: 重复提交或凭证失效, userId={}, key={}", userId, key);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复提交，若页面卡顿请刷新重试");
        }

        log.info("幂等性校验通过: userId={}, businessType={}", userId, businessType);
        return joinPoint.proceed();
    }
}
