package com.nookbook.order.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class OpenApiConfig {
    @Bean
    public RestClient restClient() {
        return RestClient.create();
    }

    @Bean
    public OpenAPI orderOpenApi() {
        final String scheme = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("NookBook Order Service API")
                        .version("1.0.0")
                        .description("Order processing, checkout, cancellation, and Admin analytics"))
                .addSecurityItem(new SecurityRequirement().addList(scheme))
                .components(new Components().addSecuritySchemes(
                        scheme,
                        new SecurityScheme()
                                .name(scheme)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
