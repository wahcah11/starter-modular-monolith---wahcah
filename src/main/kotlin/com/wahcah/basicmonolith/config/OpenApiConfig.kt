package com.wahcah.basicmonolith.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    @Bean
    fun basicMonolithOpenApi(): OpenAPI = OpenAPI().info(
        Info()
            .title("Basic Monolith API")
            .description("Dokumentasi API untuk seluruh modul Basic Monolith")
            .version("1.0.0"),
    )
}
