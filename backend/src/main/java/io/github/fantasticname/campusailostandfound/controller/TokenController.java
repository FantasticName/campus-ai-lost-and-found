package io.github.fantasticname.campusailostandfound.controller;

import io.github.fantasticname.campusailostandfound.annotation.RequireAuth;
import io.github.fantasticname.campusailostandfound.common.Result;
import io.github.fantasticname.campusailostandfound.context.UserContext;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 幂等性凭证控制器
 * 
 * @author FantasticName
 */
@RestController
@RequestMapping("/token")
public class TokenController {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserService userService;

    private static final String SUBMIT_TOKEN_PREFIX = "submit_token:";

    @GetMapping("/get")
    @RequireAuth
    public Result<String> getSubmitToken(@RequestParam String businessType) {
        Long userId = UserContext.getUserId();
        String token = UUID.randomUUID().toString().replace("-", "");
        String key = SUBMIT_TOKEN_PREFIX + userId + ":" + businessType + ":" + token;
        
        // 存储到 Redis，有效期 5 分钟
        redisTemplate.opsForValue().set(key, 1, 5, TimeUnit.MINUTES);
        
        return Result.success(token);
    }
}
