package com.apartment;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 住宅公寓管理系统 - 后端启动类
 */
@SpringBootApplication
@MapperScan(basePackages = "com.apartment")
public class ApartmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApartmentApplication.class, args);
    }
}
