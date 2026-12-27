package cn.edu.sdupsl.labor.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("山东政法学院 - 大学生劳动教育修养评价与实践管理平台 API")
                        .version("1.0.0-M1")
                        .description("第一阶段（M1：架构底座与班级级权限系统）RESTful 接口文档，纯图文轻量化架构。")
                        .contact(new Contact().name("山东政法学院劳动教育平台研发组")));
    }
}
