package io.github.fantasticname.campusailostandfound.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI限流注解
 * 
 * @author FantasticName
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AiRateLimit {
    int value() default 20; // 每天限制次数
}
