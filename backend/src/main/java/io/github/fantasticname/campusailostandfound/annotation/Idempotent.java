package io.github.fantasticname.campusailostandfound.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等性校验注解 (Token机制)
 * 
 * @author FantasticName
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
    /**
     * 业务标识，用于构建 Redis Key
     */
    String value() default "";
}
