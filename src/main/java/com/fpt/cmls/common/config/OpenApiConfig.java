package com.fpt.cmls.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI cmlsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CMLS Backend API")
                        .description("Hệ thống Quản lý Kinh doanh Vật liệu Xây dựng & Vận tải — Công ty TNHH Thương mại & Vận tải Dũng Hiền")
                        .version("1.0.0")
                        .contact(new Contact().name("CMLS Engineering Team")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Nhập JWT access token (không cần tiền tố 'Bearer ')")));
    }
}
