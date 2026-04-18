package io.github.fantasticname.campusailostandfound.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类
 * 
 * @author FantasticName
 */
@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire}")
    private long expire;

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成token
     *
     * @param claims 负载
     * @return token
     */
    public String createToken(Map<String, Object> claims) {
        log.debug("生成 JWT Token: claims={}", claims);
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expire * 1000);
        
        String token = Jwts.builder()
                .claims(claims)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSecretKey())
                .compact();
        log.debug("JWT Token 生成成功");
        return token;
    }

    /**
     * 解析token
     *
     * @param token token
     * @return 负载
     */
    public Claims parseToken(String token) {
        log.debug("解析 JWT Token");
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSecretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            log.debug("JWT Token 解析成功: userId={}", claims.get("userId"));
            return claims;
        } catch (Exception e) {
            log.error("JWT Token 解析失败: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * 判断token是否过期
     *
     * @param expiration 过期时间
     * @return 是否过期
     */
    public boolean isTokenExpired(Date expiration) {
        return expiration.before(new Date());
    }
}
