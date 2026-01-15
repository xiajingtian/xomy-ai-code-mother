package com.github.xomy;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.github.xomy.mapper")
public class ThumbXomyApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThumbXomyApplication.class, args);
    }

}
