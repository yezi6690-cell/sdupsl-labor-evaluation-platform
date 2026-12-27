package cn.edu.sdupsl.labor;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("cn.edu.sdupsl.labor.mapper")
public class LaborPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(LaborPlatformApplication.class, args);
    }
}
