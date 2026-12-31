package org.example.lmsservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.example.lmsservice.common.config.LmsProperties;

@SpringBootApplication
@EnableCaching
@EnableConfigurationProperties(LmsProperties.class)
public class LmsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LmsServiceApplication.class, args);
    }

}
