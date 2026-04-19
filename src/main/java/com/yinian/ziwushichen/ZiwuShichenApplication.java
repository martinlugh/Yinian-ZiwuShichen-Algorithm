package com.yinian.ziwushichen;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 宜年子午时辰健康评估系统启动类
 * 基于可穿戴设备数据，结合中医子午流注理论进行健康评估
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.yinian.ziwushichen.mapper")
public class ZiwuShichenApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZiwuShichenApplication.class, args);
    }
}
