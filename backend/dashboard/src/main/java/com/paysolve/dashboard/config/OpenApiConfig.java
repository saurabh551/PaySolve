package com.paysolve.dashboard.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.properties.SwaggerUiConfigParameters;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerIndexTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.TransformedResource;

import java.nio.charset.StandardCharsets;

@Configuration
public class OpenApiConfig {

    @Bean
    public SwaggerIndexTransformer swaggerIndexTransformer(
            SwaggerUiConfigProperties config, SwaggerUiOAuthProperties oauth,
            SwaggerUiConfigParameters parameters, SwaggerWelcomeCommon welcome,
            ObjectMapperProvider mapper) {
        var defaults = new SwaggerIndexPageTransformer(config, oauth, parameters, welcome, mapper);
        return (request, resource, chain) -> {
            Resource result = defaults.transform(request, resource, chain);
            if (!"index.css".equals(result.getFilename())) {
                return result;
            }

            // Hide the definition picker and the link below the API title.
            String css = result.getContentAsString(StandardCharsets.UTF_8) + """
                    .swagger-ui .topbar .download-url-wrapper,
                    .swagger-ui .info a[href="/v3/api-docs"] {
                        display: none;
                    }
                    """;
            return new TransformedResource(result, css.getBytes(StandardCharsets.UTF_8));
        };
    }

    @Bean
    public OpenAPI customOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("PaySolve API")
                        .version("1.0")
                        .description("Secure APIs for Transactions, Refunds, Admin operations")
                )
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .name("bearerAuth")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )
                );
    }
}
