package io.github.fantasticname.campusailostandfound.aspect;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.constant.UserConstant;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 鉴权切面
 * 
 * @author FantasticName
 */
@Aspect
@Component
@Slf4j
public class AuthAspect {

    @Autowired
    private UserService userService;

    @Autowired
    private io.github.fantasticname.campusailostandfound.service.StatisticsService statisticsService;

    @Around("@annotation(requireAuth) || @within(requireAuth)")
    public Object doAuth(ProceedingJoinPoint joinPoint, RequireAuth requireAuth) throws Throwable {
        
        // 如果注解是通过 @within 匹配的（类级别），则需要获取类上的注解
        if (requireAuth == null) {
            requireAuth = joinPoint.getTarget().getClass().getAnnotation(RequireAuth.class);
        }
        
        // 从http请求中获取当前登录用户信息
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        
        String url = request.getRequestURI();
        log.debug("权限校验开始: url={}, requiredRole={}", url, requireAuth != null ? requireAuth.value() : "null");

        try {
            // 登录token鉴权
            User loginUser = userService.getLoginUser(request);
            
            // 存入上下文
            UserContext.set(loginUser);
            
            // 记录活跃用户
            statisticsService.recordUserActivity(loginUser.getId());

            if (requireAuth != null) {
                // 从方法注解中拿到的权限角色
                String requiredRole = requireAuth.value();
                
                // 校验用户是否已经被封号
                if (loginUser.getStatus() != UserConstant.STATUS_NORMAL) { 
                    log.warn("权限校验失败: 用户已被封禁, userId={}, status={}", loginUser.getId(), loginUser.getStatus());
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "账号已被封禁");
                }

                // 校验用户角色是否符合要求
                if (UserConstant.ADMIN_ROLE.equals(requiredRole) && !UserConstant.ADMIN_ROLE.equals(loginUser.getRole())) {
                    log.warn("权限校验失败: 角色不匹配, userId={}, required={}, actual={}", 
                            loginUser.getId(), requiredRole, loginUser.getRole());
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权访问");
                }
            }
            
            log.debug("权限校验通过: userId={}, role={}", loginUser.getId(), loginUser.getRole());
            return joinPoint.proceed();
        } finally {
            // 清理上下文
            UserContext.clear();
            log.debug("权限校验清理上下文: url={}", url);
        }
    }
}
