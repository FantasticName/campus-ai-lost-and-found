package io.github.fantasticname.campusailostandfound.config;

import io.github.fantasticname.campusailostandfound.interceptor.TraceIdInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web配置类
 * 
 * @author FantasticName
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private TraceIdInterceptor traceIdInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(traceIdInterceptor)
                .addPathPatterns("/**")
                .order(0);
    }

    // @Override
    // public void addResourceHandlers(ResourceHandlerRegistry registry) {
    //     // 将访问 /upload/** 的请求映射到项目根目录下的 uploads 文件夹
    //     registry.addResourceHandler("/upload/**")
    //             .addResourceLocations("file:uploads/");
    // }
}
