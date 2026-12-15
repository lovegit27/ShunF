package com.shunlu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.shunlu.mapper")
public class ShunluApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShunluApplication.class, args);
    }
}
