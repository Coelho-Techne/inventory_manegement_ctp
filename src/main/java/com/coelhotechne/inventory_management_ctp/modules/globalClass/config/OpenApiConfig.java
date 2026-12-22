package com.coelhotechne.inventory_management_ctp.modules.globalClass.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

//Contrato da API em /v3/api-docs (JSON para gerar o client do frontend) e /swagger-ui.html.
//So responde com SPRINGDOC_ENABLED=true; as rotas publicas (login, cadastro) ignoram o token
@Configuration
public class OpenApiConfig {
    private static final String BEARER = "bearer-jwt";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("Inventory Management Ctp API").version("v2")
                        .description("Token de POST /api/v1/auth/login no header Authorization: Bearer <accessToken>. "
                                + "Erros no formato application/problem+json (RFC 9457); validacao com a lista errors [{field, message}]."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
