package io.github.fantasticname.campusailostandfound;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 校园AI失物招领平台启动类
 * 
 * @author FantasticName
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
@EnableCaching
public class CampusAiLostAndFoundApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusAiLostAndFoundApplication.class, args);
    }

}
