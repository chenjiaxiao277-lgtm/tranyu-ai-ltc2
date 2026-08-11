package com.tranyu.ltc;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.tranyu.ltc")
@MapperScan({"com.tranyu.ltc.foundation.persistence", "com.tranyu.ltc.metadata.definition.persistence"})
public class LtcApplication {
    public static void main(String[] args) {
        SpringApplication.run(LtcApplication.class, args);
    }
}
