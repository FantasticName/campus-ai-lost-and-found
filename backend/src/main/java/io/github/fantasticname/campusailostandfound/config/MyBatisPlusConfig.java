package io.github.fantasticname.campusailostandfound.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus配置类
 * 
 * @author FantasticName
 */
@Configuration
// 扫描指定包路径下的所有 Mapper 接口，并自动为它们创建代理实现类。代替mybatis的xml配置
@MapperScan("io.github.fantasticname.campusailostandfound.mapper")
public class MyBatisPlusConfig {

    /**
     * 分页插件配置
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        // 创建 MyBatis-Plus 的 核心拦截器对象, 往这个拦截器里加入不同的“内拦截器”（InnerInterceptor），就能给 MyBatis 增加相应的功能。
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 向拦截器中添加一个 分页内拦截器，并指定数据库类型为 MySQL。
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        // 把配置好的拦截器对象返回，Spring 会把它作为 Bean 注册到容器中。
        return interceptor;
    }
}
